package com.bennybar.luli_for_reddit.state

import com.bennybar.luli_for_reddit.settings.Settings
import com.bennybar.luli_for_reddit.feature.media.blursNsfw
import com.bennybar.luli_for_reddit.feature.media.OpenNsfwCommunities
import com.bennybar.luli_for_reddit.feature.feed.HideRules
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.PostType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Port of test/content_filters_test.dart. */
class ContentFiltersTest {
    // Built directly (Post.fromData needs android.net.Uri, unavailable in JVM tests).
    private fun post(title: String, sub: String = "pics", nsfw: Boolean = false) = Post(
        id = title.hashCode().toString(),
        fullname = "t3_${title.hashCode()}",
        title = title,
        subreddit = sub,
        subredditPrefixed = "r/$sub",
        author = "someone",
        score = 1,
        numComments = 0,
        upvoteRatio = 1.0,
        createdUtc = 0,
        permalink = "",
        url = "https://example.com",
        domain = "example.com",
        type = PostType.LINK,
        over18 = nsfw,
    )

    /** "N posts hidden · Why?" (#419) names the filter that hid each post, NSFW first. */
    @Test
    fun ruleNamesTheFilterThatHides() {
        val f = ContentFilters(keywords = listOf("Cat"), subreddits = listOf("pics"), domains = listOf("example.com"), hideNsfw = true)
        assertEquals("nsfw" to "", f.rule(post("anything", nsfw = true)))
        assertEquals("subreddit" to "pics", f.rule(post("a cat", sub = "pics")))
        assertEquals("keyword" to "Cat", f.rule(post("My CAT sleeps", sub = "aww")))
        assertEquals("domain" to "example.com", f.rule(post("Dogs", sub = "aww")))
        // Its own page still shows a filtered community's posts.
        assertEquals("domain" to "example.com", f.rule(post("Dogs", sub = "pics"), viewingSubreddit = "pics"))
        assertNull(ContentFilters().rule(post("Dogs")))
    }

    @Test
    fun keywordsMatchWholeWordsOnlyInAnyScript() {
        val f = ContentFilters(keywords = listOf("cat", "מלחמה"))
        assertTrue(f.hides(post("My cat sleeps")))
        assertTrue(f.hides(post("Cat!")))
        assertFalse(f.hides(post("Vacation photos")))
        assertFalse(f.hides(post("Category theory")))
        assertTrue(f.hides(post("עדכון מלחמה היום")))
    }

    @Test
    fun subredditFilterSparesTheSubredditsOwnPage() {
        val f = ContentFilters(subreddits = listOf("politics"))
        val p = post("Hi", sub = "Politics")
        assertTrue(f.hides(p))
        assertFalse(f.hides(p, viewingSubreddit = "politics"))
    }

    @Test
    fun hideNsfwCoversSearchUnlessTurnedOff() {
        assertTrue(ContentFilters(hideNsfw = true).hidesNsfwInSearch)
        assertFalse(ContentFilters(hideNsfw = true, hideNsfwInSearch = false).hidesNsfwInSearch)
        assertFalse(ContentFilters().hidesNsfwInSearch)
    }

    @Test
    fun hideNsfw() {
        assertTrue(ContentFilters(hideNsfw = true).hides(post("x", nsfw = true)))
        assertFalse(ContentFilters().hides(post("x", nsfw = true)))
    }

    @Test
    fun hideNsfwKeepsSafePostsAndAppliesOnTheSubredditsOwnPage() {
        val f = ContentFilters(hideNsfw = true)
        assertFalse(f.isEmpty) // the feed list runs the filter at all
        assertFalse(f.hides(post("safe")))
        // Unlike a filtered subreddit, an NSFW one's page hides them too (it says so instead).
        assertTrue(f.hides(post("x", sub = "nsfwsub", nsfw = true), viewingSubreddit = "nsfwsub"))
    }

    @Test
    fun hideNsfwCanSpareCommunitiesAndCustomFeedsOwnPages() {
        // #535: off, only Home's feeds hide them.
        val p = post("x", sub = "nsfwsub", nsfw = true)
        assertEquals("nsfw" to "", ContentFilters(hideNsfw = true).rule(p, page = true))
        val f = ContentFilters(hideNsfw = true, hideNsfwInCommunities = false)
        assertEquals("nsfw" to "", f.rule(p))
        assertNull(f.rule(p, page = true))
        assertFalse(f.hidesNsfwInCommunities)
        assertTrue(HideRules.isPage("nsfwsub") && HideRules.isPage("m::me::feed"))
        assertFalse(HideRules.isPage("") || HideRules.isPage("popular") || HideRules.isPage("All"))
    }

    @Test
    fun nsfwIsNotBlurredInAnOpenNsfwCommunityWithThatOff() {
        val p = post("x", sub = "NsfwSub", nsfw = true)
        val off = Settings(blurNsfwInCommunities = false)
        assertTrue(blursNsfw(p, off))
        OpenNsfwCommunities.names += "nsfwsub"
        try {
            assertFalse(blursNsfw(p, off))
            assertTrue(blursNsfw(p, Settings()))
            assertTrue(blursNsfw(post("x", sub = "other", nsfw = true), off))
        } finally {
            OpenNsfwCommunities.names -= "nsfwsub"
        }
    }

    @Test
    fun aFilterForOneCommunityOnlyWorksThere() { // #552
        val f = ContentFilters(keywords = listOf(scopedFilter("meme", "pics"), "cat"), flairs = listOf(scopedFilter("news", "aww")), domains = listOf(scopedFilter("x.com", "pics")))
        assertEquals("keyword" to scopedFilter("meme", "pics"), f.rule(post("A Meme", sub = "Pics")))
        assertNull(f.rule(post("A Meme", sub = "aww")))
        assertEquals("keyword" to "cat", f.rule(post("my cat", sub = "pics")))
        assertEquals("keyword" to "cat", f.rule(post("my cat", sub = "aww")))
        assertEquals("pics", filterCommunity(scopedFilter("x.com", "pics")))
        assertEquals("x.com", filterText(scopedFilter("x.com", "pics")))
        assertNull(filterCommunity("cat"))
    }
}
