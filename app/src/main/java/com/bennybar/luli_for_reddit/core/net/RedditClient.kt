package com.bennybar.luli_for_reddit.core.net

import com.bennybar.luli_for_reddit.auth.AuthRepository
import com.bennybar.luli_for_reddit.core.Analytics
import com.bennybar.luli_for_reddit.core.AppJson
import com.bennybar.luli_for_reddit.core.RedditConstants
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.storage.SecureStore
import com.bennybar.luli_for_reddit.core.str
import com.bennybar.luli_for_reddit.core.obj
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException

/**
 * A non-2xx answer from Reddit. [reason] is Reddit's machine-readable cause
 * when it sends one, e.g. "private", "banned" or "quarantined".
 */
class RedditApiException(val statusCode: Int, val reason: String? = null, override val message: String? = null) :
    Exception("HTTP $statusCode${if (reason != null) " ($reason)" else ""}") {
    override fun toString(): String = "HTTP $statusCode${if (reason != null) " ($reason)" else ""}"
}

/** A GET result: the JSON body and whether it was served from the offline cache. */
data class ApiResult(val json: JsonElement, val fromCache: Boolean = false)

/**
 * Authenticated client for oauth.reddit.com. Attaches the bearer token, a
 * compliant User-Agent and `raw_json=1`, transparently refreshes the access
 * token once on a 401, surfaces rate-limit headers, serves a disk-cache copy
 * when offline, and in website-session mode talks to www.reddit.com like a
 * logged-in browser instead.
 */
class RedditClient(
    private val store: SecureStore,
    private val auth: AuthRepository,
    private val cache: ResponseCache,
    private val onRateLimit: (RateLimit) -> Unit,
    private val cacheEnabled: () -> Boolean,
) {
    private val http = Http.client
    // Cache writes run here, off the request's path.
    private val cacheScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Auth-mode config, lazily loaded and refreshed on login / switch / resume.
    private val configLock = Mutex()
    // Bumped by invalidateAuthConfig: a read that started before it is for the account
    // before, and mustn't count as this one's.
    private val generation = java.util.concurrent.atomic.AtomicInteger(0)
    @Volatile private var loadedGeneration = -1
    @Volatile private var webMode = false
    @Volatile private var webCookie: String? = null
    @Volatile private var webModhash: String? = null
    // Prefix for response-cache keys, so one account's cached pages are never
    // served to another.
    @Volatile private var cacheUser = ""
    // Held in memory rather than read from encrypted storage on every request.
    @Volatile private var username = ""
    @Volatile private var token: String? = null
    @Volatile private var tokenExpiry: Long? = null

    /** Force a re-read of the auth mode on the next request (login / account switch). */
    fun invalidateAuthConfig() {
        generation.incrementAndGet()
        token = null
        tokenExpiry = null
    }

    private suspend fun ensureConfig() {
        if (loadedGeneration == generation.get()) return
        configLock.withLock {
            val gen = generation.get()
            if (loadedGeneration == gen) return
            webMode = store.authMode() == "web"
            webCookie = if (webMode) store.webCookie() else null
            webModhash = if (webMode) store.webModhash() else null
            username = store.username() ?: ""
            cacheUser = username.lowercase()
            loadedGeneration = gen
        }
    }

    /** The request URL for the current mode. Web mode appends `.json` to listing GETs. */
    private fun reqUrl(path: String, isGet: Boolean): String {
        if (!webMode) return RedditConstants.OAUTH_API_BASE + path
        val base = RedditConstants.WEB_API_BASE
        return if (isGet && !path.contains("/api/")) "$base$path.json" else "$base$path"
    }

    private suspend fun validToken(): String {
        if (token == null) {
            token = store.accessToken()
            tokenExpiry = store.tokenExpiry()
        }
        val expiry = tokenExpiry
        val expired = expiry == null || System.currentTimeMillis() > expiry
        if (token.isNullOrEmpty() || expired) {
            auth.refresh()?.let {
                token = it
                tokenExpiry = store.tokenExpiry()
                return it
            }
        }
        return token ?: ""
    }

    private suspend fun authorize(b: Request.Builder, method: String): Request.Builder {
        if (webMode) {
            // With a current token_v2 (see WebToken.kt).
            webCookie?.let { if (needsNewToken(it)) refreshWebToken() }
            b.header("User-Agent", RedditConstants.WEB_USER_AGENT)
            webCookie?.let { b.header("cookie", it) }
            if (method != "GET") webModhash?.let { b.header("X-Modhash", it) }
        } else {
            b.header("Authorization", "bearer ${validToken()}")
            b.header("User-Agent", RedditConstants.userAgent(username.ifEmpty { null }))
        }
        return b
    }

    private val renewLock = Mutex()
    @Volatile private var renewedAt = 0L

    /**
     * A new token_v2 for the website session, saved with it. One renewal at a
     * time; after a failed one, waits 5 minutes before trying again; after a
     * token Reddit [rejected], a minute (one it just issued being refused
     * means something else is wrong).
     */
    private suspend fun refreshWebToken(rejected: Boolean = false): Boolean {
        val cookie = webCookie ?: return false
        val user = username
        return renewLock.withLock {
            if (webCookie != cookie) return@withLock true // renewed meanwhile
            val wait = if (rejected) 60_000 else 5 * 60_000
            if (System.currentTimeMillis() - renewedAt < wait) return@withLock false
            val fresh = renewWebToken(cookie)
            renewedAt = System.currentTimeMillis()
            if (fresh == null) return@withLock false
            // An account switch while renewing: the fresh cookie is the old account's.
            if (loadedGeneration != generation.get() || username != user) return@withLock false
            webCookie = fresh
            store.updateWebCookie(fresh, user)
            true
        }
    }

    /**
     * The website session's cookies with a current token_v2, for loading
     * reddit.com pages (Reddit Home): the saved one has usually expired after
     * the app was closed a day.
     */
    suspend fun freshWebCookie(): String? {
        ensureConfig()
        webCookie?.let { if (needsNewToken(it)) refreshWebToken() }
        return webCookie
    }

    /** Whether requests go through the website session (website sign-in). */
    suspend fun isWebMode(): Boolean {
        ensureConfig()
        return webMode
    }

    /**
     * One of Reddit's app GraphQL operations (persisted: by name and hash), as
     * the website session, whose token_v2 the API takes as a bearer token. For
     * what the website's .json endpoints refuse (search). Returns `data`.
     */
    suspend fun gql(operation: String, hash: String, variables: JsonObject): JsonObject {
        ensureConfig()
        webCookie?.let { if (needsNewToken(it)) refreshWebToken() }
        val body = buildJsonObject {
            put("operationName", operation)
            put("variables", variables)
            putJsonObject("extensions") {
                putJsonObject("persistedQuery") {
                    put("version", 1)
                    put("sha256Hash", hash)
                }
            }
        }.toString()
        suspend fun send(): Pair<Int, String> {
            val req = Request.Builder().url("https://cf.gql-fed.reddit.com/")
                .header("Authorization", "Bearer ${webCookie?.let { cookieValue(it, "token_v2") }.orEmpty()}")
                .header("User-Agent", RedditConstants.WEB_USER_AGENT)
                .header("Accept", "application/json")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
            http.await(req).use { res -> return res.code to withContext(Dispatchers.IO) { res.body.string() } }
        }
        var (status, text) = send()
        // A token Reddit no longer takes gets a 401/403: renew it, retry once.
        if ((status == 401 || status == 403) && refreshWebToken(rejected = true)) {
            send().let { status = it.first; text = it.second }
        }
        val json = withContext(Dispatchers.Default) { runCatching { AppJson.parseToJsonElement(text) }.getOrNull() }
        return json["data"].obj() ?: throw RedditApiException(status, message = json["errors"][0]["message"].str())
    }

    /**
     * One of the website's own GraphQL operations (by name), as the website session: following a
     * post, which the API's follow_post accepts and then doesn't do (#554). Returns `data`.
     */
    suspend fun webGql(operation: String, input: JsonObject): JsonObject = withContext(Dispatchers.IO) {
        ensureConfig()
        val cookie = freshWebCookie() ?: throw RedditApiException(401)
        val body = buildJsonObject {
            put("operation", operation)
            putJsonObject("variables") { put("input", input) }
            put("csrf_token", cookieValue(cookie, "csrf_token").orEmpty())
        }.toString()
        val req = Request.Builder().url("${RedditConstants.WEB_API_BASE}/svc/shreddit/graphql")
            .header("cookie", cookie)
            .header("User-Agent", RedditConstants.WEB_USER_AGENT)
            .header("Accept", "application/json")
            // As bytes: text gets "; charset=utf-8" on its type, which this address answers with a 400.
            .post(body.encodeToByteArray().toRequestBody("application/json".toMediaType()))
            .build()
        http.await(req).use { res ->
            val json = runCatching { AppJson.parseToJsonElement(res.body.string()) }.getOrNull()
            json["data"].obj() ?: throw RedditApiException(res.code, message = json["errors"][0]["message"].str())
        }
    }

    private fun buildUrl(path: String, isGet: Boolean, query: Map<String, Any?>): String {
        val url = reqUrl(path, isGet).toHttpUrl().newBuilder()
        for ((k, v) in query) if (v != null) url.addQueryParameter(k, v.toString())
        url.addQueryParameter("raw_json", "1")
        return url.build().toString()
    }

    private fun captureRateLimit(res: Response) {
        val rem = res.header("x-ratelimit-remaining")
        if (rem == null) {
            // A 429 without the usual headers can still say when to come back.
            val retry = res.header("retry-after")?.toDoubleOrNull()?.toInt()
            if (res.code == 429 && retry != null) onRateLimit(RateLimit(remaining = 0, used = 0, resetSeconds = retry))
            return
        }
        onRateLimit(
            RateLimit(
                remaining = rem.toDoubleOrNull()?.toInt() ?: 0,
                used = res.header("x-ratelimit-used")?.toDoubleOrNull()?.toInt() ?: 0,
                resetSeconds = res.header("x-ratelimit-reset")?.toDoubleOrNull()?.toInt() ?: 0,
            ),
        )
    }

    /**
     * Executes [method] on [url], refreshing the token and retrying once on a
     * 401 (OAuth mode). Returns status + body text.
     */
    private suspend fun execute(method: String, url: String, body: RequestBody?): Pair<Int, String> {
        suspend fun once(): Pair<Int, String> {
            val req = authorize(Request.Builder().url(url).method(method, body), method).build()
            http.await(req).use { res ->
                captureRateLimit(res)
                return res.code to withContext(Dispatchers.IO) { res.body.string() }
            }
        }
        var result = once()
        if (!webMode && result.first == 401) {
            val newToken = auth.refresh()
            if (newToken != null) {
                token = newToken
                tokenExpiry = store.tokenExpiry()
                // If the retry itself fails, fall through to the original answer.
                result = try { once() } catch (_: IOException) { result }
                // Browsing without an account (no username): a brand-new app-only token
                // refused as well means Reddit no longer takes the saved Client ID.
                if (result.first == 401 && username.isEmpty()) auth.accessEnded.value = true
            }
        }
        // Anonymous error stats: the address as a template, never its names or ids.
        if (result.first >= 400) Analytics.apiError(url, result.first)
        return result
    }

    /**
     * 4xx/5xx is a real failure: throw, so optimistic UI rolls back and
     * screens show an error instead of treating the error body as empty.
     */
    private fun parseOrThrow(status: Int, text: String): JsonElement? {
        val json = if (text.isBlank()) null else runCatching { AppJson.parseToJsonElement(text) }.getOrNull()
        if (status >= 400) {
            throw RedditApiException(status, reason = json["reason"].str(), message = json["message"].str())
        }
        return json
    }

    private val cacheOn: Boolean get() = cacheEnabled()

    /** Cache key; same shape as the Flutter build's so its cache carries over. */
    private fun cacheKey(path: String, query: Map<String, Any?>): String =
        "$cacheUser|$path?" + query.entries.filter { it.value != null }.joinToString("&") { "${it.key}=${it.value}" }

    /**
     * The last cached response for this exact request, without touching the
     * network — so a feed can paint instantly and replace it when the network
     * answers.
     */
    suspend fun cached(path: String, query: Map<String, Any?> = emptyMap(), maxAgeMillis: Long? = null): JsonElement? {
        if (!cacheOn) return null
        ensureConfig()
        return cache.read(cacheKey(path, query), maxAgeMillis)
    }

    /**
     * GET [path] (relative to the API base). Retries once on a network error
     * (a stale socket dies on the first attempt), then falls back to the
     * offline cache when enabled.
     */
    suspend fun getResult(path: String, query: Map<String, Any?> = emptyMap()): ApiResult {
        ensureConfig()
        val url = buildUrl(path, isGet = true, query)
        // The cache key for the account that made the request: an account
        // switch while it's in flight must not file it under the new one.
        val key = cacheKey(path, query)
        var lastError: IOException? = null
        for (attempt in 0 until 2) {
            try {
                val (status, text) = execute("GET", url, null)
                // Big responses (a thread is ~250KB): parse off the main thread,
                // and don't make the caller wait for the cache write.
                val json = withContext(Dispatchers.Default) { parseOrThrow(status, text) }
                    ?: throw RedditApiException(status, message = "Unexpected response from Reddit (HTTP $status). Please try again.")
                if (cacheOn && status == 200 && key == cacheKey(path, query)) {
                    cacheScope.launch { cache.write(key, text) }
                }
                return ApiResult(json)
            } catch (e: IOException) {
                lastError = e
                if (attempt == 0) delay(250)
            }
        }
        Analytics.apiError(url, 0)
        if (cacheOn) cache.read(cacheKey(path, query))?.let { return ApiResult(it, fromCache = true) }
        throw lastError!!
    }

    suspend fun get(path: String, query: Map<String, Any?> = emptyMap()): JsonElement = getResult(path, query).json

    /** Form-encoded POST. */
    suspend fun post(path: String, data: Map<String, Any?> = emptyMap()): JsonElement? {
        ensureConfig()
        val form = FormBody.Builder().apply {
            for ((k, v) in data) if (v != null) add(k, v.toString())
        }.build()
        val (status, text) = execute("POST", buildUrl(path, isGet = false, emptyMap()), form)
        return parseOrThrow(status, text)
    }

    /**
     * Form-encoded POST to Reddit's API host. With the website sign-in, as the
     * session's token_v2 (a bearer token, as [gql] sends it): some endpoints
     * refuse the website's cookies (the media upload lease answers 403, and
     * www has no convert_rte_body_format). Otherwise [post].
     */
    suspend fun postApi(path: String, data: Map<String, Any?> = emptyMap()): JsonElement? {
        ensureConfig()
        if (!webMode) return post(path, data)
        webCookie?.let { if (needsNewToken(it)) refreshWebToken() }
        suspend fun send(): Pair<Int, String> {
            val req = apiPostRequest(path, data, webCookie?.let { cookieValue(it, "token_v2") }.orEmpty())
            http.await(req).use { res ->
                captureRateLimit(res)
                return res.code to withContext(Dispatchers.IO) { res.body.string() }
            }
        }
        var (status, text) = send()
        // A token Reddit no longer takes: renew it, retry once.
        if ((status == 401 || status == 403) && refreshWebToken(rejected = true)) {
            send().let { status = it.first; text = it.second }
        }
        if (status >= 400) Analytics.apiError(RedditConstants.OAUTH_API_BASE + path, status)
        return parseOrThrow(status, text)
    }

    /**
     * GET from Reddit's API host. With the website sign-in, as the session's token_v2,
     * like [postApi]: www has no /api/user_data_by_account_ids (#501). Otherwise [get].
     */
    suspend fun getApi(path: String, query: Map<String, Any?> = emptyMap()): JsonElement {
        ensureConfig()
        if (!webMode) return get(path, query)
        webCookie?.let { if (needsNewToken(it)) refreshWebToken() }
        val url = (RedditConstants.OAUTH_API_BASE + path).toHttpUrl().newBuilder().apply {
            for ((k, v) in query) if (v != null) addQueryParameter(k, v.toString())
            addQueryParameter("raw_json", "1")
        }.build()
        suspend fun send(): Pair<Int, String> {
            val req = Request.Builder().url(url)
                .header("Authorization", "Bearer ${webCookie?.let { cookieValue(it, "token_v2") }.orEmpty()}")
                .header("User-Agent", RedditConstants.WEB_USER_AGENT)
                .build()
            http.await(req).use { res ->
                captureRateLimit(res)
                return res.code to withContext(Dispatchers.IO) { res.body.string() }
            }
        }
        var (status, text) = send()
        // A token Reddit no longer takes: renew it, retry once.
        if ((status == 401 || status == 403) && refreshWebToken(rejected = true)) {
            send().let { status = it.first; text = it.second }
        }
        if (status >= 400) Analytics.apiError(url.toString(), status)
        return parseOrThrow(status, text) ?: throw RedditApiException(status)
    }

    /** POST with a JSON body (submit_gallery_post, multireddit APIs). */
    suspend fun postJson(path: String, json: String): JsonElement? {
        ensureConfig()
        val (status, text) = execute("POST", buildUrl(path, isGet = false, emptyMap()), json.toRequestBody(JSON))
        return parseOrThrow(status, text)
    }

    /** Form-encoded PUT (e.g. updating a multireddit's model). */
    suspend fun putForm(path: String, data: Map<String, Any?>): JsonElement? {
        ensureConfig()
        val form = FormBody.Builder().apply {
            for ((k, v) in data) if (v != null) add(k, v.toString())
        }.build()
        val (status, text) = execute("PUT", buildUrl(path, isGet = false, emptyMap()), form)
        return parseOrThrow(status, text)
    }

    suspend fun put(path: String, json: String): JsonElement? {
        ensureConfig()
        val (status, text) = execute("PUT", buildUrl(path, isGet = false, emptyMap()), json.toRequestBody(JSON))
        return parseOrThrow(status, text)
    }

    suspend fun delete(path: String, query: Map<String, Any?> = emptyMap()): JsonElement? {
        ensureConfig()
        val (status, text) = execute("DELETE", buildUrl(path, isGet = false, query), null)
        return parseOrThrow(status, text)
    }

    suspend fun clearCache() = cache.clear()

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()

        /** [postApi]'s request: the API host, the session's token_v2 as the bearer, no cookies. */
        internal fun apiPostRequest(path: String, data: Map<String, Any?>, token: String): Request {
            val form = FormBody.Builder().apply {
                for ((k, v) in data) if (v != null) add(k, v.toString())
            }.build()
            val url = (RedditConstants.OAUTH_API_BASE + path).toHttpUrl().newBuilder().addQueryParameter("raw_json", "1").build()
            return Request.Builder().url(url)
                .header("Authorization", "Bearer $token")
                .header("User-Agent", RedditConstants.WEB_USER_AGENT)
                .post(form)
                .build()
        }
    }
}
