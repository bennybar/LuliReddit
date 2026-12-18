package com.bennybar.luli_for_reddit.feature.media

import android.content.pm.ActivityInfo
import org.junit.Assert.assertEquals
import org.junit.Test

/** The video rotate button (#496). */
class RotatedOrientationTest {
    @Test
    fun `portrait turns to landscape either way up`() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, rotatedOrientation(landscapeNow = false))
    }

    @Test
    fun `landscape, the button's or auto-rotate's, goes back to portrait`() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, rotatedOrientation(landscapeNow = true))
    }
}
