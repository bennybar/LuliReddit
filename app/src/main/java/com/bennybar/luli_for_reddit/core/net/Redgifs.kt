package com.bennybar.luli_for_reddit.core.net

import android.net.Uri
import com.bennybar.luli_for_reddit.core.AppJson
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.str
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import okhttp3.Request
import java.util.concurrent.TimeUnit

// RedGifs links point at a web page, not a playable file. Their public API
// hands out an anonymous temporary token, which then resolves a clip id to
// its HD (with sound) / SD mp4.
object Redgifs {
    private val client by lazy {
        Http.client.newBuilder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(8, TimeUnit.SECONDS).build()
    }
    @Volatile private var token: String? = null

    /**
     * Resolved clips by id: (HD, SD) and when, so a feed scrolled back and forth asks once.
     * Not for good: the addresses are signed for the token's network and stop working.
     */
    private val resolved = java.util.concurrent.ConcurrentHashMap<String, Pair<Pair<String?, String?>, Long>>()
    private const val KEEP_MS = 2 * 60 * 60_000L

    /**
     * Drops [url]'s resolved addresses (they stopped playing), so the next [resolve] asks
     * again, with a new token: the old one may be for another network.
     */
    fun forget(url: String) {
        id(url)?.let { resolved.remove(it) }
        token = null
    }

    /** The clip id in a RedGifs URL (`/watch/<id>`, `/ifr/<id>`, `i.redgifs.com/i/<id>.jpg`). */
    fun id(url: String): String? {
        val u = runCatching { Uri.parse(url) }.getOrNull() ?: return null
        if (u.host?.lowercase()?.endsWith("redgifs.com") != true) return null
        val segs = u.pathSegments.filter { it.isNotEmpty() }
        if (segs.size < 2 || segs[0] !in setOf("watch", "ifr", "i")) return null
        return segs[1].substringBefore('.').substringBefore('-').lowercase().ifEmpty { null }
    }

    /**
     * The best playable mp4 for a RedGifs URL, or null if it can't be resolved.
     * Both files carry the clip's sound; [hd] false picks the smaller mobile
     * one, for the feed (#310). Reddit's own copy of the clip is silent.
     */
    suspend fun resolve(url: String, hd: Boolean = true): String? {
        val id = id(url) ?: return null
        val (h, s) = resolved[id]?.takeIf { System.currentTimeMillis() - it.second < KEEP_MS }?.first ?: lookups.computeIfAbsent(id) { key ->
            // The feed card and the full-screen viewer often ask for the same clip at
            // once: one lookup (and one token) for both.
            scope.async { lookup(key).also { lookups.remove(key) } }
        }.await() ?: return null
        // Some HD files are more than a phone can decode ("format isn't supported", #469)
        // while the feed plays the SD one: the players fall back to it, same sound.
        if (hd && h != null && s != null) com.bennybar.luli_for_reddit.feature.media.VideoFallbacks.remember(h, listOf(s))
        return if (hd) h ?: s else s ?: h
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lookups = java.util.concurrent.ConcurrentHashMap<String, Deferred<Pair<String?, String?>?>>()

    /**
     * (HD, SD) for clip [id]. A slow or refused moment (a dropped connection, a 429 or a
     * 5xx) is tried again: giving up played Reddit's silent copy instead (#323). An
     * expired token (temporary ones last a day, tied to the network) gets a fresh one.
     */
    private suspend fun lookup(id: String): Pair<String?, String?>? {
        repeat(3) { attempt ->
            if (attempt > 0) delay(600L * attempt)
            try {
                val t = token ?: client.newCall(Request.Builder().url("https://api.redgifs.com/v2/auth/temporary").build())
                    .execute().use { res -> if (res.isSuccessful) AppJson.parseToJsonElement(res.body.string())["token"].str() else null }
                    ?.also { token = it } ?: return@repeat
                client.newCall(
                    Request.Builder().url("https://api.redgifs.com/v2/gifs/$id").header("Authorization", "Bearer $t").build(),
                ).execute().use { res ->
                    when {
                        res.code == 401 -> token = null
                        res.code == 429 || res.code >= 500 -> Unit
                        !res.isSuccessful -> return null // Gone, or never was.
                        else -> {
                            val urls = AppJson.parseToJsonElement(res.body.string())["gif"]["urls"]
                            val h = urls["hd"].str()
                            val s = urls["sd"].str()
                            if (h == null && s == null) return null
                            return (h to s).also { resolved[id] = it to System.currentTimeMillis() }
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            }
        }
        return null
    }
}
