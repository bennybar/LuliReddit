package com.bennybar.luli_for_reddit.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwitchThumbTest {
    @Test
    fun monochromeTickOnSameColourThumbIsHidden() {
        // #352: Monochrome draws the tick and the thumb in (nearly) the same colour.
        assertTrue(tickHidden(Color.White, Color(0xFFF2F2F2)))
        assertTrue(tickHidden(Color(0xFF1B1B1B), Color(0xFF303030)))
    }

    @Test
    fun usualPaletteTickIsReadable() {
        // A tinted palette: a dark green tick on a white thumb.
        assertFalse(tickHidden(Color(0xFF0E3A26), Color.White))
    }
}
