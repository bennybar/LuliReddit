package com.bennybar.luli_for_reddit.feature.feed

import com.bennybar.luli_for_reddit.data.PostSort
import com.bennybar.luli_for_reddit.data.TopTime
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.PostType
import com.bennybar.luli_for_reddit.state.ContentFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Read posts: For You hides them at the next load (#490); the Hide read posts button (#493). */
class HideReadTest {
    private fun post(id: String, reason: String? = "For you") = Post(
        id = id, fullname = "t3_$id", title = id, subreddit = "pics", subredditPrefixed = "r/pics",
        author = "someone", score = 1, numComments = 0, upvoteRatio = 1.0, createdUtc = 0,
        permalink = "", url = "", domain = "", type = PostType.SELF, feedReason = reason,
    )

    private fun ids(vararg s: String) = s.map { post(it) }

    private fun shown(state: FeedState) =
        HideRules(state.readAtLoad, emptySet(), emptySet(), emptySet(), ContentFilters(), null).let { r -> state.posts.filter { r.why(it) == null }.map { it.id } }

    @Test
    fun `a post read after the list loaded stays until the next load`() {
        val loaded = FeedState(ids("a", "b", "c"), PostSort.HOT, TopTime.DAY, readAtLoad = setOf("a"))
        // b read meanwhile (Mark read on scroll): still there.
        assertEquals(listOf("b", "c"), shown(loaded))
        // The next load sees it read.
        assertEquals(listOf("c"), shown(loaded.copy(readAtLoad = setOf("a", "b"))))
    }

    @Test
    fun `a new page hides its read posts but not ones already in the list`() {
        val loaded = FeedState(ids("a", "b", "c"), PostSort.HOT, TopTime.DAY, after = "t3_c", readAtLoad = emptySet())
        // b and d read by now; b was shown before, d is new; c comes again at the page boundary.
        val more = loaded.plusPage(ids("c", "d", "e"), "t3_e", read = setOf("b", "c", "d"))
        assertEquals(setOf("d"), more.readAtLoad)
        assertEquals(listOf("a", "b", "c", "c", "e"), shown(more))
        assertEquals("t3_e", more.after)
    }

    // #492
    @Test
    fun `each look further back goes twice as far, up to 4,000 posts`() {
        var s = FeedState(emptyList(), PostSort.HOT, TopTime.DAY, after = "t3_z", lookedAt = 725)
        val steps = List(4) { s = s.lookingFurther(); s.lookUntil - s.lookedAt }
        assertEquals(listOf(1000, 2000, 4000, 4000), steps)
    }

    @Test
    fun `hiding read posts goes to the first post left below the one on top`() {
        // The issue's example: 1–3 read, 3 on top; 4 onward unread.
        val before = ids("1", "2", "3", "4", "5", "6", "7")
        val read = setOf("1", "2", "3")
        assertEquals("4", firstLeftFrom(before, read, top = "3"))
        // Read posts below the top are skipped too.
        assertEquals("6", firstLeftFrom(before, setOf("3", "4", "5"), top = "3"))
    }

    @Test
    fun `no scroll when the top post stays, is unknown, or nothing is left below`() {
        val before = ids("1", "2", "3")
        assertNull(firstLeftFrom(before, setOf("1"), top = "2"))
        assertNull(firstLeftFrom(before, setOf("1"), top = null))
        assertNull(firstLeftFrom(before, setOf("2", "3"), top = "2"))
    }
}
