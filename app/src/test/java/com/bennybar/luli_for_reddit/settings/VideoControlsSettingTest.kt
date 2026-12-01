package com.bennybar.luli_for_reddit.settings

import org.junit.Assert.assertFalse
import org.junit.Test

/** Full-screen videos keep opening with their controls unless it's turned on (#365). */
class VideoControlsSettingTest {
    @Test
    fun `controls show by default`() {
        assertFalse(Settings().viewerControlsHidden)
    }
}
