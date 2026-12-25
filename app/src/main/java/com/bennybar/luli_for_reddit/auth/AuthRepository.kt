package com.bennybar.luli_for_reddit.auth

import android.util.Base64
import com.bennybar.luli_for_reddit.core.AppJson
import com.bennybar.luli_for_reddit.core.RedditConstants
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.int
import com.bennybar.luli_for_reddit.core.net.Http
import com.bennybar.luli_for_reddit.core.net.await
import com.bennybar.luli_for_reddit.core.storage.SecureStore
import com.bennybar.luli_for_reddit.core.str
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import okhttp3.FormBody
import okhttp3.Request
import java.io.IOException

/** Thrown during the interactive login with a human-readable, actionable message. */
class AuthException(override val message: String) : Exception(message) {
    override fun toString() = message
}

class AuthRepository(private val store: SecureStore) {
    private val http = Http.client

    private fun basicAuth(clientId: String): String =
        "Basic " + Base64.encodeToString("$clientId:".toByteArray(), Base64.NO_WRAP)

    private suspend fun tokenRequest(clientId: String, form: Map<String, String>, username: String? = null): Pair<Int, JsonElement?> {
        val body = FormBody.Builder().apply { form.forEach { (k, v) -> add(k, v) } }.build()
        val req = Request.Builder().url(RedditConstants.ACCESS_TOKEN_URL).post(body)
            .header("Authorization", basicAuth(clientId))
            .header("User-Agent", RedditConstants.userAgent(username))
            .build()
        http.await(req).use { res ->
            val text = withContext(Dispatchers.IO) { res.body.string() }
            return res.code to runCatching { AppJson.parseToJsonElement(text) }.getOrNull()
        }
    }

    /**
     * Website-session login (no API key). The UI captures reddit.com cookies
     * in a WebView; verify them by fetching the logged-in user (which also
     * yields the modhash for write actions) and persist the session.
     */
    suspend fun completeWebLogin(cookie: String): Pair<String, String?> {
        val req = Request.Builder().url("${RedditConstants.WEB_API_BASE}/api/me.json")
            .header("cookie", cookie)
            .header("User-Agent", RedditConstants.WEB_USER_AGENT)
            .build()
        val body = try {
            http.await(req).use { res ->
                // Too many requests or a server error says nothing about the sign-in: the
                // sign-in screen keeps the session rather than starting over.
                if (res.code == 429 || res.code >= 500) throw IOException("HTTP ${res.code}")
                withContext(Dispatchers.IO) { res.body.string() }
            }
        } catch (e: IOException) {
            throw AuthException("Could not reach Reddit: ${e.message}")
        }
        val data = runCatching { AppJson.parseToJsonElement(body) }.getOrNull()["data"]
        val username = data["name"].str()
        val modhash = data["modhash"].str()
        if (username.isNullOrEmpty()) {
            throw AuthException("Reddit login didn't complete. Please finish signing in and try again.")
        }
        store.saveWebSession(username, cookie, modhash)
        return username to modhash
    }

    /**
     * Reddit refused the saved Client ID while browsing without an account: it ended
     * sign-in-free access with API keys (from January 12, 2027). The root then shows
     * "Sign in to keep using Ilay" instead of feeds that can only fail.
     */
    val accessEnded = MutableStateFlow(false)

    /** Fetches and stores an app-only access token for [clientId]; null if refused/unreachable. */
    private suspend fun appOnlyToken(clientId: String): String? = try {
        val (code, data) = tokenRequest(
            clientId,
            mapOf(
                "grant_type" to RedditConstants.INSTALLED_CLIENT_GRANT,
                "device_id" to RedditConstants.VALIDATION_DEVICE_ID,
            ),
        )
        if (clientIdRejected(code, data["error"].str())) accessEnded.value = true
        val token = if (code == 200) data["access_token"].str() else null
        if (token != null) {
            val expiresIn = data["expires_in"].int() ?: 3600
            store.saveTokens(token, null, System.currentTimeMillis() + (expiresIn - 60) * 1000L)
        }
        token
    } catch (_: Exception) {
        null
    }

    // Single-flight guard: concurrent 401s share one in-flight refresh so the
    // refresh token isn't spent multiple times in parallel.
    private val refreshLock = Mutex()
    @Volatile private var refreshing: Deferred<String?>? = null
    private val refreshScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Refreshes the access token. Returns it, or null if refresh isn't possible (re-login). */
    suspend fun refresh(): String? {
        val job = refreshLock.withLock {
            // Its own scope, so one caller being cancelled doesn't fail the rest.
            refreshing?.takeIf { it.isActive } ?: refreshScope.async { doRefresh() }.also { refreshing = it }
        }
        return job.await()
    }

    /** Drops a refresh in flight (an account switch): its token belongs to the old account. */
    fun forgetRefresh() {
        refreshing = null
    }

    private suspend fun doRefresh(): String? {
        val forUser = store.username()
        val refreshToken = store.refreshToken()
        val clientId = store.clientId()
        // Browsing without an account: app-only tokens can't be refreshed,
        // so mint a new one the same way.
        if (refreshToken == null && clientId != null && store.authMode() == "anon") return appOnlyToken(clientId)
        if (refreshToken == null || clientId == null) return null
        return try {
            val (code, data) = tokenRequest(
                clientId,
                mapOf("grant_type" to RedditConstants.GRANT_REFRESH_TOKEN, "refresh_token" to refreshToken),
                username = store.username(),
            )
            if (code != 200) return null
            val accessToken = data["access_token"].str() ?: return null
            // The account was switched while this was in flight: the token is
            // the old account's — storing it would act as them under the new one.
            if (store.username() != forUser || store.refreshToken() != refreshToken) return null
            val expiresIn = data["expires_in"].int() ?: 3600
            store.saveTokens(accessToken, null, System.currentTimeMillis() + (expiresIn - 60) * 1000L)
            accessToken
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        /**
         * Whether a token answer means Reddit refused the Client ID itself: 401/403, or
         * its OAuth error for an unknown or unregistered client. Not being offline (no
         * answer at all), a 5xx or a 429, which pass.
         */
        fun clientIdRejected(status: Int, error: String?): Boolean =
            status == 401 || status == 403 || error == "invalid_client" || error == "unauthorized_client"
    }
}

