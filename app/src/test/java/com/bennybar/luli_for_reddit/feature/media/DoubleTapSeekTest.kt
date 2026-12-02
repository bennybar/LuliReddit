package com.bennybar.luli_for_reddit.feature.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubleTapSeekTest {
    @Test fun thirdsPickTheZone() {
        assertEquals(TapZone.Back, tapZone(10f, 900f))
        assertEquals(TapZone.Back, tapZone(299f, 900f))
        assertEquals(TapZone.Middle, tapZone(450f, 900f))
        assertEquals(TapZone.Forward, tapZone(601f, 900f))
        assertEquals(TapZone.Middle, tapZone(5f, 0f))
    }

    @Test fun tapsInARowAddUp() {
        val a = nextSeek(null, TapZone.Forward, 1_000)
        assertEquals(10, a.seconds)
        val b = nextSeek(a, TapZone.Forward, 1_500)
        assertEquals(20, b.seconds)
        assertEquals(30, nextSeek(b, TapZone.Forward, 2_200).seconds)
    }

    @Test fun anotherSideOrAPauseStartsOver() {
        val a = nextSeek(null, TapZone.Forward, 1_000)
        assertEquals(SeekFlash(TapZone.Back, 10, 1_200), nextSeek(a, TapZone.Back, 1_200))
        assertEquals(10, nextSeek(a, TapZone.Forward, 1_000 + SEEK_CHAIN_MS + 1).seconds)
    }

    @Test fun aSingleTapCarriesOnlyAFreshRunOnItsSide() {
        val a = nextSeek(null, TapZone.Back, 1_000)
        assertTrue(continuesSeek(a, TapZone.Back, 1_400))
        assertFalse(continuesSeek(a, TapZone.Forward, 1_400))
        assertFalse(continuesSeek(a, TapZone.Middle, 1_400))
        assertFalse(continuesSeek(a, TapZone.Back, 1_000 + SEEK_CHAIN_MS + 1))
        assertFalse(continuesSeek(null, TapZone.Back, 1_400))
    }
}
