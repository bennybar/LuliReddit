package com.bennybar.luli_for_reddit.core

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.URLDecoder
import java.util.TimeZone

class CountlyTest {
    private val tz = TimeZone.getTimeZone("Asia/Jerusalem")
    private val now = 1_795_939_200_000L // 2026-11-29 08:00 UTC, a Sunday

    @Test
    fun everyRequestHidesTheIpAndCarriesOnlyTheRegion() {
        val b = Countly.base("dev-1", "il", "ilay-android", "2.0.125", now, tz)
        assertEquals(Countly.APP_KEY, b["app_key"])
        assertEquals("dev-1", b["device_id"])
        assertEquals("0.0.0.0", b["ip_address"])
        assertEquals("IL", b["country_code"])
        assertEquals("10", b["hour"]) // 08:00 UTC is 10:00 in Israel
        assertEquals("0", b["dow"])
        assertEquals("120", b["tz"])
        assertEquals(now.toString(), b["timestamp"])
        // No city, location or IP of its own, ever.
        assertFalse(b.keys.any { it == "city" || it == "location" })
        // A region that isn't one is left out, not guessed.
        assertNull(Countly.base("d", "", "s", "1", now, tz)["country_code"])
        assertNull(Countly.base("d", "419", "s", "1", now, tz)["country_code"])
        assertNull(Countly.base("d", null, "s", "1", now, tz)["country_code"])
    }

    @Test
    fun sessionsAndEvents() {
        val begin = Countly.beginSession(Countly.base("d", "US", "s", "1", now, tz), mapOf("_os" to "Android", "_app_version" to "2.0.125"))
        assertEquals("1", begin["begin_session"])
        val metrics = AppJson.parseToJsonElement(begin["metrics"]!!).jsonObject
        assertEquals("Android", metrics["_os"]!!.jsonPrimitive.content)
        assertEquals("2.0.125", metrics["_app_version"]!!.jsonPrimitive.content)

        val end = Countly.endSession(Countly.base("d", "US", "s", "1", now, tz), 42)
        assertEquals("1", end["end_session"])
        assertEquals("42", end["session_duration"])
        assertEquals("60", Countly.sessionDuration(Countly.base("d", "US", "s", "1", now, tz), 60)["session_duration"])

        val e = Countly.event("api_error", mapOf("endpoint" to "/r/{sub}/hot", "status" to 503, "skip" to null), now, tz = tz)
        assertEquals("api_error", e["key"]!!.jsonPrimitive.content)
        assertEquals(1, e["count"]!!.jsonPrimitive.content.toInt())
        val seg = e["segmentation"]!!.jsonObject
        assertEquals("/r/{sub}/hot", seg["endpoint"]!!.jsonPrimitive.content)
        assertEquals(503, seg["status"]!!.jsonPrimitive.content.toInt())
        assertFalse("skip" in seg)
        assertNull(e["dur"])
        assertEquals(1.5, Countly.event("thread_load", emptyMap(), now, dur = 1.5, tz = tz)["dur"]!!.jsonPrimitive.content.toDouble(), 0.0)
        assertNull(Countly.event("x", emptyMap(), now, tz = tz)["segmentation"])

        val req = Countly.events(Countly.base("d", "US", "s", "1", now, tz), listOf(e))
        val events = AppJson.parseToJsonElement(req["events"]!!) as JsonArray
        assertEquals(1, events.size)
    }

    @Test
    fun loginMethodIsACustomUserProperty() {
        val r = Countly.userDetails(Countly.base("d", "US", "s", "1", now, tz), mapOf("login_method" to "website"))
        val details = AppJson.parseToJsonElement(r["user_details"]!!).jsonObject
        assertEquals(setOf("custom"), details.keys) // nothing about the person
        assertEquals("website", details["custom"]!!.jsonObject["login_method"]!!.jsonPrimitive.content)
        assertEquals("0.0.0.0", r["ip_address"])
    }

    @Test
    fun bulkBodyIsAFormWithTheRequests() {
        val r1 = Countly.request(Countly.sessionDuration(Countly.base("d", "US", "s", "1", now, tz), 5))
        val r2 = Countly.request(Countly.endSession(Countly.base("d", "US", "s", "1", now, tz), 7))
        val body = Countly.bulkBody(listOf(r1, r2))
        val form = body.split('&').associate { it.substringBefore('=') to URLDecoder.decode(it.substringAfter('='), "UTF-8") }
        assertEquals(Countly.APP_KEY, form["app_key"])
        val requests = AppJson.parseToJsonElement(form["requests"]!!) as JsonArray
        assertEquals(2, requests.size)
        assertEquals("7", requests[1].jsonObject["session_duration"]!!.jsonPrimitive.content)
    }

    @Test
    fun endpointsLoseNamesIdsAndQueries() {
        fun t(u: String) = Countly.endpointTemplate(u)
        assertEquals("/r/{sub}/hot", t("https://oauth.reddit.com/r/AskReddit/hot?limit=25&after=t3_abc12"))
        assertEquals("/r/{sub}/comments/{id}/{slug}", t("https://oauth.reddit.com/r/pics/comments/1abc2de/my_cat_photo/?sort=top"))
        assertEquals("/comments/{id}", t("https://oauth.reddit.com/comments/1abc2de"))
        assertEquals("/user/{user}/about", t("https://oauth.reddit.com/user/some_person/about"))
        assertEquals("/api/multi/user/{user}/m/{multi}", t("https://oauth.reddit.com/api/multi/user/me/m/news"))
        assertEquals("/by_id/{ids}", t("https://oauth.reddit.com/by_id/t3_a1b2c,t3_d4e5f"))
        assertEquals("/api/info", t("https://oauth.reddit.com/api/info?id=t3_x1y2z"))
        assertEquals("/search", t("https://oauth.reddit.com/search?q=private+words"))
        assertEquals("/api/morechildren", t("https://oauth.reddit.com/api/morechildren"))
        assertEquals("/svc/shreddit/feeds/home-feed", t("https://www.reddit.com/svc/shreddit/feeds/home-feed?after=xyz"))
        assertEquals("/api/{id}", t("https://oauth.reddit.com/api/t1_abc99"))
        assertEquals("/", t("https://oauth.reddit.com/"))
        assertEquals("/api/v1/{sub}/post_requirements.json", t("https://oauth.reddit.com/api/v1/AskReddit/post_requirements.json"))
    }

    @Test
    fun mediaHostsAndProvidersAreOnlyKinds() {
        assertEquals("reddit_image", Countly.mediaHostKind("i.redd.it"))
        assertEquals("reddit_preview", Countly.mediaHostKind("external-preview.redd.it"))
        assertEquals("reddit_video", Countly.mediaHostKind("v.redd.it"))
        assertEquals("imgur", Countly.mediaHostKind("i.imgur.com"))
        assertEquals("redgifs", Countly.mediaHostKind("media.redgifs.com"))
        assertEquals("other", Countly.mediaHostKind("example.org"))
        assertEquals("unknown", Countly.mediaHostKind(null))
        assertEquals("api.groq.com", Countly.providerHost("https://api.groq.com/openai/v1"))
        assertEquals("localhost", Countly.providerHost("http://localhost:11434/v1"))
    }

    @Test
    fun crashTextLosesLinksAndNames() {
        val s = Countly.scrub("IllegalStateException: failed https://oauth.reddit.com/r/pics/hot?x=1 for r/AskReddit by u/someone (t3_abc12)\n\tat a.b.C.d(C.kt:10)")
        assertFalse("reddit.com" in s)
        assertFalse("AskReddit" in s)
        assertFalse("someone" in s)
        assertFalse("t3_abc12" in s)
        assertTrue("r/<name>" in s && "u/<name>" in s && "<url>" in s && "<id>" in s)
        assertTrue("at a.b.C.d(C.kt:10)" in s)
    }

    @Test
    fun throttleCapsPerKindAndInAll() {
        val t = Throttle(perKey = 2, total = 3)
        assertTrue(t.allow("a"))
        assertTrue(t.allow("a"))
        assertFalse(t.allow("a"))
        assertTrue(t.allow("b"))
        assertFalse(t.allow("c")) // 3 in all
        t.reset()
        assertTrue(t.allow("a"))
    }

    @Test
    fun queueKeepsTheNewestWithinItsCap() {
        val file = File.createTempFile("countly", ".jsonl").apply { delete() }
        try {
            val q = RequestQueue(file, cap = 3)
            fun r(n: Int): JsonObject = Countly.request(mapOf("n" to n.toString()))
            for (n in 1..5) q.add(r(n))
            assertEquals(3, q.size())
            assertEquals(listOf("3", "4", "5"), q.peek(10).map { it["n"]!!.jsonPrimitive.content })
            q.drop(2)
            assertEquals(listOf("5"), q.peek(10).map { it["n"]!!.jsonPrimitive.content })
            // Read back from disk by a new queue (the app restarted).
            assertEquals(1, RequestQueue(file, cap = 3).size())
            q.clear()
            assertEquals(0, q.size())
            assertFalse(file.exists())
        } finally {
            file.delete()
        }
    }

    @Test
    fun durationBuckets() {
        assertEquals("<0.5s", Countly.durationBucket(120))
        assertEquals("1-2s", Countly.durationBucket(1_500))
        assertEquals("8s+", Countly.durationBucket(20_000))
    }
}
