package com.bennybar.luli_for_reddit.core

import android.net.Uri
import com.bennybar.luli_for_reddit.nav.Route
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinksTest {
    private fun route(url: String) = routeForRedditUrl(Uri.parse(url))

    @Test
    fun `search links open search`() {
        assertEquals(Route.Search(query = "cats"), route("https://www.reddit.com/search?q=cats"))
        assertEquals(Route.Search(subreddit = "pics", query = "cats"), route("https://www.reddit.com/r/pics/search/?q=cats&restrict_sr=1"))
        assertNull(route("https://www.reddit.com/search"))
        assertEquals(Route.Subreddit("pics"), route("https://www.reddit.com/r/pics/search"))
    }

    @Test
    fun `a community's pages without a screen are left to the web`() {
        assertNull(route("https://www.reddit.com/r/pics/wiki/index"))
        assertNull(route("https://www.reddit.com/r/pics/about/rules"))
        assertNull(route("https://www.reddit.com/r/pics/submit"))
        assertEquals(Route.Subreddit("pics"), route("https://www.reddit.com/r/pics/top/"))
        assertEquals(Route.User("me"), route("https://www.reddit.com/user/me/submitted"))
    }
}
