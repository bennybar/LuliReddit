package com.bennybar.luli_for_reddit.feature.media

import androidx.compose.ui.geometry.Rect
import com.bennybar.luli_for_reddit.nav.MediaViewer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Where a picture, a video or a GIF grows out of and shrinks back into (#319, #326). */
class MediaSourceTest {
    private val added = mutableListOf<Pair<String, MediaSources.Spot>>()

    private fun spot(key: String, rect: Rect, visible: Float = 1f, radius: Float = 16f) =
        MediaSources.Spot().also {
            it.rect = rect
            it.visible = visible
            it.radius = radius
            MediaSources.put(key, it)
            added += key to it
        }

    @After fun clear() = added.forEach { (k, s) -> MediaSources.remove(k, s) }

    @Test fun anImageGrowsOutOfItsCardWithThePicturesShape() {
        spot("p1", Rect(0f, 100f, 400f, 300f))
        val s = Growth(MediaViewer.Image("u", source = "p1", aspect = 1.5f)).spot()!!
        assertEquals(Rect(0f, 100f, 400f, 300f), s.rect)
        assertEquals(1.5f, s.aspect)
        assertEquals(16f, s.radius)
        // Unknown size: the spot's own shape.
        assertEquals(2f, Growth(MediaViewer.Image("u", source = "p1")).spot()!!.aspect)
    }

    @Test fun aSpotMostlyScrolledAwayIsNotUsed() {
        spot("p2", Rect(0f, 0f, 100f, 100f), visible = 0.4f)
        assertNull(Growth(MediaViewer.Image("u", source = "p2")).spot())
        assertNull(Growth(MediaViewer.Image("u", source = "nowhere")).spot())
    }

    @Test fun aCommentsImageIsFoundByItsAddress() {
        spot(MediaSources.urlKey("https://i.redd.it/a.jpg"), Rect(10f, 10f, 110f, 60f))
        assertEquals(Rect(10f, 10f, 110f, 60f), Growth(MediaViewer.Image("https://i.redd.it/a.jpg")).spot()!!.rect)
    }

    @Test fun aGalleryShrinksIntoItsPageIfShownElseTheCard() {
        spot("g", Rect(0f, 0f, 400f, 300f))
        spot("g#1", Rect(50f, 0f, 250f, 300f))
        val g = Growth(MediaViewer.Gallery(listOf("a", "b", "c"), widths = listOf(100, 300, 0), heights = listOf(100, 100, 0), source = "g", initialIndex = 1))
        assertEquals(Rect(50f, 0f, 250f, 300f), g.spot()!!.rect)
        assertEquals(3f, g.spot()!!.aspect)
        g.page = 2
        assertEquals(Rect(0f, 0f, 400f, 300f), g.spot()!!.rect)
        // No size: the spot's.
        assertEquals(400f / 300f, g.spot()!!.aspect)
    }

    @Test fun aCommunitysCircleStillGrowsAsASquare() {
        val s = Growth(MediaViewer.Image("u", from = listOf(10f, 20f, 80f, 80f))).spot()!!
        assertEquals(Rect(10f, 20f, 90f, 100f), s.rect)
        assertEquals(40f, s.radius)
        assertEquals(1f, s.aspect)
    }

    @Test fun anOlderSpotForTheSameKeyDoesntRemoveTheNewOne() {
        val old = spot("p3", Rect(0f, 0f, 10f, 10f))
        spot("p3", Rect(0f, 0f, 20f, 20f))
        MediaSources.remove("p3", old)
        assertEquals(20f, MediaSources.shown("p3")!!.rect.width)
    }

    @Test fun aVideoGrowsOutOfItsClip() {
        spot("v1", Rect(0f, 200f, 400f, 425f))
        val s = Growth(MediaViewer.Video("https://v.redd.it/x/HLSPlaylist.m3u8", source = "v1", aspect = 16f / 9f)).spot()!!
        assertEquals(Rect(0f, 200f, 400f, 425f), s.rect)
        assertEquals(16f / 9f, s.aspect)
        // Unknown size: the clip's own shape.
        assertEquals(400f / 225f, Growth(MediaViewer.Video("u", source = "v1")).spot()!!.aspect)
        assertEquals("v1", Growth(MediaViewer.Video("u", source = "v1")).spotKey())
    }

    @Test fun aVideoWithNoSpotFades() {
        spot("v2", Rect(0f, 0f, 100f, 100f), visible = 0.2f)
        assertNull(Growth(MediaViewer.Video("u", source = "v2")).spot())
        // A link's video (a comment's) has no spot: it fades as before.
        spot(MediaSources.urlKey("https://i.imgur.com/a.mp4"), Rect(0f, 0f, 100f, 100f))
        assertNull(Growth(MediaViewer.Video("https://i.imgur.com/a.mp4")).spot())
    }
}
