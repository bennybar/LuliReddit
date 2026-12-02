package com.bennybar.luli_for_reddit.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PressMorphTest {
    @Test fun aQuickTapStaysPressedForTheMinimum() {
        // Press and release in the same frame (a tap in a scrolling list).
        assertEquals(MIN_PRESS_SHOWN_MS, pressHoldMillis(1000, 1000))
        assertEquals(MIN_PRESS_SHOWN_MS - 60, pressHoldMillis(1000, 1060))
    }

    @Test fun aLongPressLetsGoAtOnce() {
        assertEquals(0L, pressHoldMillis(1000, 1000 + MIN_PRESS_SHOWN_MS))
        assertEquals(0L, pressHoldMillis(1000, 5000))
    }

    @Test fun aClockGoingBackDoesntHoldLongerThanTheMinimum() {
        assertEquals(MIN_PRESS_SHOWN_MS, pressHoldMillis(2000, 1000))
    }
}
