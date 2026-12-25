package com.bennybar.luli_for_reddit.core

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.net.URLEncoder
import java.util.Calendar
import java.util.TimeZone

/**
 * Countly's write API (our own server, countly.ibarak.org), built by hand —
 * no Countly SDK, which tracker scanners flag. Everything here is plain and
 * testable; [Analytics] does the timing and sending.
 *
 * Each request is a flat object of Countly's /i parameters (nested ones as
 * JSON strings, as the SDKs send them), queued and sent in batches to /i/bulk.
 */
object Countly {
    const val SERVER = "https://countly.ibarak.org"
    const val APP_KEY = "94c4d8e5d52ca17bd39538db857056e8061ed55a"

    /**
     * Countly finds a city from the sender's IP unless told otherwise: every
     * request carries this address instead, which matches no location, so the
     * only place data is the phone's own region ([base]'s country_code).
     */
    const val NO_IP = "0.0.0.0"

    /** The fields every request carries. [countryCode]: the phone's region, e.g. "IL" (none: omitted). */
    fun base(deviceId: String, countryCode: String?, sdk: String, appVersion: String, nowMs: Long, tz: TimeZone = TimeZone.getDefault()): MutableMap<String, String> {
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMs }
        return linkedMapOf(
            "app_key" to APP_KEY,
            "device_id" to deviceId,
            "timestamp" to nowMs.toString(),
            "hour" to cal.get(Calendar.HOUR_OF_DAY).toString(),
            "dow" to (cal.get(Calendar.DAY_OF_WEEK) - 1).toString(), // Sunday = 0
            "tz" to (tz.getOffset(nowMs) / 60_000).toString(),
            "sdk_name" to sdk,
            "sdk_version" to appVersion,
            "ip_address" to NO_IP,
        ).apply { countryCode?.uppercase()?.takeIf { it.matches(Regex("[A-Z]{2}")) }?.let { put("country_code", it) } }
    }

    /** A session starts: with the device [metrics] (Countly only reads them here). */
    fun beginSession(base: MutableMap<String, String>, metrics: Map<String, String>) = base.apply {
        put("begin_session", "1")
        put("metrics", obj(metrics).toString())
    }

    /** [seconds] more of the running session. */
    fun sessionDuration(base: MutableMap<String, String>, seconds: Int) = base.apply { put("session_duration", seconds.toString()) }

    /** The session ends, with its last [seconds]. */
    fun endSession(base: MutableMap<String, String>, seconds: Int) = base.apply {
        put("end_session", "1")
        put("session_duration", seconds.toString())
    }

    fun events(base: MutableMap<String, String>, events: List<JsonObject>) = base.apply {
        put("events", buildJsonArray { events.forEach { add(it) } }.toString())
    }

    fun crash(base: MutableMap<String, String>, crash: JsonObject) = base.apply { put("crash", crash.toString()) }

    /** Sets custom user properties of this install (Countly's Users view counts installs by them). */
    fun userDetails(base: MutableMap<String, String>, custom: Map<String, String>) = base.apply {
        put("user_details", buildJsonObject { put("custom", obj(custom)) }.toString())
    }

    /** One event; [dur] in seconds. Segmentation values: strings, numbers or booleans. */
    fun event(key: String, segmentation: Map<String, Any?> = emptyMap(), nowMs: Long, dur: Double? = null, count: Int = 1, tz: TimeZone = TimeZone.getDefault()): JsonObject {
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMs }
        return buildJsonObject {
            put("key", key)
            put("count", count)
            if (dur != null) put("dur", dur)
            put("timestamp", nowMs)
            put("hour", cal.get(Calendar.HOUR_OF_DAY))
            put("dow", cal.get(Calendar.DAY_OF_WEEK) - 1)
            val seg = segmentation.filterValues { it != null }
            if (seg.isNotEmpty()) put("segmentation", obj(seg))
        }
    }

    /** The form body of one /i/bulk call. */
    fun bulkBody(requests: List<JsonObject>): String =
        "app_key=" + enc(APP_KEY) + "&requests=" + enc(buildJsonArray { requests.forEach { add(it) } }.toString())

    fun request(params: Map<String, String>): JsonObject = buildJsonObject { params.forEach { (k, v) -> put(k, v) } }

    private fun obj(map: Map<String, Any?>): JsonObject = buildJsonObject {
        map.forEach { (k, v) ->
            when (v) {
                null -> {}
                is Number -> put(k, v)
                is Boolean -> put(k, v)
                else -> put(k, v.toString())
            }
        }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    // ---------------------------------------------------------------- privacy

    // The segment after one of these names someone or something: kept as a placeholder.
    private val named: Map<String, String> = mapOf(
        "r" to "{sub}", "u" to "{user}", "user" to "{user}", "m" to "{multi}",
        "comments" to "{id}", "by_id" to "{ids}", "duplicates" to "{id}",
    )

    /**
     * A Reddit API address as a template, with no names, ids or query in it:
     * "https://oauth.reddit.com/r/pics/comments/abc12/title?x=1" → "/r/{sub}/comments/{id}/{slug}".
     */
    fun endpointTemplate(url: String): String {
        val noScheme = url.substringAfter("://", url)
        val path = (if ("://" in url) noScheme.substringAfter('/', "") else noScheme).substringBefore('?').substringBefore('#')
        val segs = path.split('/').filter { it.isNotEmpty() }
        val out = ArrayList<String>()
        var i = 0
        while (i < segs.size && out.size < 6) {
            val s = segs[i]
            val prev = out.lastOrNull()
            out += when {
                prev == "{id}" && segs.getOrNull(i - 2) == "comments" -> "{slug}"
                prev != null && prev in named -> named.getValue(prev)
                // /api/v1/<community>/post_requirements: the name comes before, not after.
                segs.getOrNull(i + 1)?.startsWith("post_requirements") == true -> "{sub}"
                looksLikeId(s) -> "{id}"
                s.length > 40 -> "{x}"
                else -> s.lowercase()
            }
            i++
        }
        return "/" + out.joinToString("/")
    }

    // Reddit ids (t3_abc12, abc12) and other hashes: letters with digits.
    private fun looksLikeId(s: String) = Regex("t[0-9]_[a-z0-9]+").matches(s) ||
        (s.length >= 5 && s.any { it.isDigit() } && s.all { it.isLetterOrDigit() || it == '_' || it == '-' || it == ',' })

    /** What kind of host a media file came from, never the address itself. */
    fun mediaHostKind(host: String?): String {
        val h = host?.lowercase()?.removePrefix("www.") ?: return "unknown"
        return when {
            h == "i.redd.it" -> "reddit_image"
            h == "preview.redd.it" || h == "external-preview.redd.it" -> "reddit_preview"
            h == "v.redd.it" -> "reddit_video"
            h.endsWith("redditmedia.com") || h.endsWith("redditstatic.com") -> "reddit_static"
            h.endsWith("imgur.com") -> "imgur"
            h.endsWith("redgifs.com") -> "redgifs"
            h.endsWith("giphy.com") -> "giphy"
            h.endsWith("youtube.com") || h == "youtu.be" || h.endsWith("ytimg.com") -> "youtube"
            else -> "other"
        }
    }

    /** The host of an AI service's address (api.groq.com), the only part of it reported. */
    fun providerHost(baseUrl: String): String =
        baseUrl.substringAfter("://", baseUrl).substringBefore('/').substringBefore(':').lowercase().ifEmpty { "unknown" }

    /**
     * Text from an exception for a crash report, without what could name the
     * user or what they read: links, r/ and u/ names, and long ids are masked.
     */
    fun scrub(text: String): String = text
        .replace(Regex("https?://\\S+"), "<url>")
        .replace(Regex("(?<![A-Za-z0-9])(/?[ru])/[A-Za-z0-9_-]+"), "$1/<name>")
        .replace(Regex("\\bt[0-9]_[a-z0-9]+\\b"), "<id>")

    /** [ms] as a coarse range for a segmentation, e.g. "1-2s". */
    fun durationBucket(ms: Long): String = when {
        ms < 500 -> "<0.5s"
        ms < 1_000 -> "0.5-1s"
        ms < 2_000 -> "1-2s"
        ms < 4_000 -> "2-4s"
        ms < 8_000 -> "4-8s"
        else -> "8s+"
    }
}

/**
 * At most [perKey] reports of each kind and [total] in all, per session, so a
 * broken screen retrying in a loop can't flood the server.
 */
class Throttle(private val perKey: Int, private val total: Int) {
    private val counts = HashMap<String, Int>()
    private var sum = 0

    @Synchronized
    fun allow(key: String): Boolean {
        if (sum >= total) return false
        val n = counts[key] ?: 0
        if (n >= perKey) return false
        counts[key] = n + 1
        sum++
        return true
    }

    @Synchronized
    fun reset() {
        counts.clear()
        sum = 0
    }
}

/**
 * Requests waiting to be sent, one JSON object per line in [file]; at most
 * [cap] (the oldest go first), so a long time offline can't fill the disk.
 */
class RequestQueue(private val file: File, private val cap: Int) {
    @Synchronized
    fun add(request: JsonObject) {
        val lines = read() + request.toString()
        write(lines.takeLast(cap))
    }

    @Synchronized
    fun peek(n: Int): List<JsonObject> = read().take(n).mapNotNull { line ->
        runCatching { AppJson.parseToJsonElement(line) as? JsonObject }.getOrNull()
    }

    /** Removes the first [n], once they were sent. */
    @Synchronized
    fun drop(n: Int) = write(read().drop(n))

    @Synchronized
    fun clear() {
        file.delete()
    }

    @Synchronized
    fun size(): Int = read().size

    private fun read(): List<String> = runCatching { if (file.exists()) file.readLines().filter { it.isNotBlank() } else emptyList() }.getOrDefault(emptyList())

    private fun write(lines: List<String>) {
        runCatching {
            if (lines.isEmpty()) file.delete() else {
                val tmp = File(file.path + ".tmp")
                tmp.writeText(lines.joinToString("\n", postfix = "\n"))
                tmp.renameTo(file)
            }
        }
    }
}
