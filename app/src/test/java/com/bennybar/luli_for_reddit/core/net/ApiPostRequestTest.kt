package com.bennybar.luli_for_reddit.core.net

import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Website sign-in: uploads and Reddit's Markdown converter go to the API host as the session's token_v2. */
class ApiPostRequestTest {
    @Test
    fun `goes to the API host with the token as the bearer and no cookies`() {
        val req = RedditClient.apiPostRequest("/api/media/asset.json", mapOf("filepath" to null, "mimetype" to "image/png"), "tok")
        assertEquals("https://oauth.reddit.com/api/media/asset.json?raw_json=1", req.url.toString())
        assertEquals("POST", req.method)
        assertEquals("Bearer tok", req.header("Authorization"))
        assertNull(req.header("cookie"))
        val body = Buffer().also { req.body!!.writeTo(it) }.readUtf8()
        assertEquals("mimetype=image%2Fpng", body)
    }
}
