package com.bennybar.luli_for_reddit.feature.home

import com.bennybar.luli_for_reddit.core.parseJsonOrNull
import com.bennybar.luli_for_reddit.model.Multireddit
import com.bennybar.luli_for_reddit.model.Subreddit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Home's row of favorites (#311). */
class HomeFavoritesTest {
    private fun sub(name: String, fav: Boolean) = Subreddit(name, "r/$name", name, "", 0, userHasFavorited = fav)
    private fun multi(name: String, fav: Boolean) = Multireddit(name, name.uppercase(), "/user/me/m/$name/", emptyList(), isFavorited = fav)

    @Test
    fun favoriteFeedsComeFirstThenFavoriteCommunities() {
        val got = homeFavorites(
            listOf(multi("tech", true), multi("news", false)),
            listOf(sub("Ninjago", true), sub("AskReddit", false), sub("u_someone", true), sub("CozyPlaces", true)),
        ) { "me" }
        assertEquals(
            listOf(
                HomeFavorite("m::me::tech", "TECH", multi = true),
                HomeFavorite("Ninjago", "Ninjago", multi = false),
                HomeFavorite("CozyPlaces", "CozyPlaces", multi = false),
            ),
            got,
        )
    }

    /** A custom feed can only be starred on Reddit's site: the one Ilay opens with is there anyway (#559). */
    @Test
    fun aFeedWithoutAStarCanBeThereToo() {
        val got = homeFavorites(listOf(multi("tech", false), multi("news", false)), emptyList(), { it == "m::me::tech" }) { "me" }
        assertEquals(listOf(HomeFavorite("m::me::tech", "TECH", multi = true)), got)
    }

    /** Settings › Open Ilay with (#559): there before the lists are, gone once it isn't a favorite. */
    @Test
    fun opensWithAFavorite() {
        val feed = HomeFavorite("m::me::tech", "TECH", multi = true)
        val sub = HomeFavorite("Ninjago", "Ninjago", multi = false)
        assertEquals(feed, shownFavorite(feed.key, HomeFavorites(null, null), feed))
        assertEquals(feed, shownFavorite(feed.key, HomeFavorites(null, listOf(sub)), feed))
        assertEquals(null, shownFavorite(feed.key, HomeFavorites(emptyList(), null), feed))
        assertEquals(null, shownFavorite(null, HomeFavorites(null, null), feed)) // Back to the main feed
        assertEquals(sub, shownFavorite(sub.key, HomeFavorites(null, listOf(sub)), feed))
    }

    @Test
    fun noFavoritesNoRow() {
        assertTrue(homeFavorites(listOf(multi("a", false)), listOf(sub("b", false))) { "me" }.isEmpty())
    }

    @Test
    fun aCustomFeedReadsRedditsFavoriteFlag() {
        val starred = Multireddit.fromData(parseJsonOrNull("""{"name":"gpt","display_name":"GPT","path":"/user/me/m/gpt/","is_favorited":true}""")!!)
        val plain = Multireddit.fromData(parseJsonOrNull("""{"name":"x","path":"/user/me/m/x/"}""")!!)
        assertTrue(starred.isFavorited)
        assertFalse(plain.isFavorited)
    }
}
