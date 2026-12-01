package com.bennybar.luli_for_reddit.feature.media

import androidx.media3.common.PlaybackException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFallbacksTest {
    @After fun reset() = VideoFallbacks.clear()

    private val hls = "https://v.redd.it/abc/HLSPlaylist.m3u8?a=1&v=1&f=sd"
    private val dash = "https://v.redd.it/abc/DASHPlaylist.mpd?a=1&v=1&f=sd"
    private val mp4 = "https://v.redd.it/abc/CMAF_720.mp4?source=fallback"

    @Test fun triesTheOtherAddressesInOrderThenGivesUp() {
        VideoFallbacks.remember(hls, listOf(dash, mp4))
        assertEquals(dash, VideoFallbacks.next(hls, hls))
        assertEquals(mp4, VideoFallbacks.next(hls, dash))
        assertNull(VideoFallbacks.next(hls, mp4))
    }

    @Test fun skipsRepeatsBlanksAndTheFirstAddressItself() {
        VideoFallbacks.remember(hls, listOf(hls, mp4, mp4, " "))
        assertEquals(mp4, VideoFallbacks.next(hls, hls))
        assertNull(VideoFallbacks.next(hls, mp4))
    }

    @Test fun nothingKnownMeansNoFallback() {
        assertNull(VideoFallbacks.next(hls, hls))
        VideoFallbacks.remember(hls, listOf(dash))
        // An address that isn't one of this video's.
        assertNull(VideoFallbacks.next(hls, "https://elsewhere/x.mp4"))
    }

    @Test fun errorTextSaysWhatHappened() {
        assertTrue(videoErrorText(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS).startsWith("Reddit didn't let Ilay load"))
        assertTrue(videoErrorText(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED).startsWith("Couldn't load"))
        assertTrue(videoErrorText(PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED).contains("format isn't supported"))
    }
}
