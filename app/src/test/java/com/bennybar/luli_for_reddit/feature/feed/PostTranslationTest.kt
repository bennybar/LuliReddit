package com.bennybar.luli_for_reddit.feature.feed

import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.PostType
import org.junit.Assert.assertEquals
import org.junit.Test

class PostTranslationTest {
    private fun post(title: String, body: String) = Post(
        id = "a", fullname = "t3_a", title = title, subreddit = "de", subredditPrefixed = "r/de", author = "x", score = 1, numComments = 0, upvoteRatio = 1.0,
        createdUtc = 0, permalink = "/r/de/comments/a/", url = "", domain = "", type = PostType.SELF, selftext = body,
    )

    @Test fun showsTheTranslatedTitleAndText() {
        val p = post("Hallo", "Guten Tag")
        val shown = PostTranslation(p, "Hello", "Good day").applyTo(p)
        assertEquals("Hello", shown.title)
        assertEquals("Good day", shown.snippet)
    }

    @Test fun aPostWhoseTextChangedShowsItsOwn() {
        val edited = post("Hallo", "Guten Abend")
        assertEquals(edited, PostTranslation(post("Hallo", "Guten Tag"), "Hello", "Good day").applyTo(edited))
    }
}
