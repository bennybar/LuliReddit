package com.bennybar.luli_for_reddit.feature.media

import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.PostType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaysInlineTest {
    private fun post(type: PostType, url: String, gifMp4: String? = null, hls: String? = null) = Post(
        id = "p", fullname = "t3_p", title = "t", subreddit = "s", subredditPrefixed = "r/s", author = "a",
        score = 1, numComments = 0, upvoteRatio = 1.0, createdUtc = 0, permalink = "/x", url = url, domain = "",
        type = type, isSelf = false, gifMp4Url = gifMp4, hlsUrl = hls,
    )

    /** A GIF plays in its card through Reddit's mp4 of it, instead of one still frame (#323). */
    @Test
    fun gifsWithAnMp4PlayInTheirCard() {
        assertTrue(playsInline(post(PostType.GIF, "https://i.redd.it/a.gif", gifMp4 = "https://preview.redd.it/a.gif?format=mp4")))
        assertFalse(playsInline(post(PostType.GIF, "https://i.redd.it/a.gif")))
        assertTrue(playsInline(post(PostType.VIDEO, "https://v.redd.it/a", hls = "https://v.redd.it/a/HLSPlaylist.m3u8")))
        assertFalse(playsInline(post(PostType.IMAGE, "https://i.redd.it/a.jpg")))
    }
}
