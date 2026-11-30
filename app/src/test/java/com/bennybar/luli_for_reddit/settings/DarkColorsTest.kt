package com.bennybar.luli_for_reddit.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** #356: dark mode can have its own colours; off, one set applies to both, as before. */
class DarkColorsTest {
    private val lightSet = ColorChoice(useDynamicColor = true, seedColor = 0xFF1E88E5L, paletteStyle = PaletteStyle.TONAL_SPOT)
    private val darkSet = ColorChoice(useDynamicColor = false, seedColor = 0xFFEA4335L, paletteStyle = PaletteStyle.MONOCHROME)

    private fun settings(separate: Boolean) = Settings(
        useDynamicColor = lightSet.useDynamicColor,
        seedColor = lightSet.seedColor,
        paletteStyle = lightSet.paletteStyle,
        separateDarkColors = separate,
        darkUseDynamicColor = darkSet.useDynamicColor,
        darkSeedColor = darkSet.seedColor,
        darkPaletteStyle = darkSet.paletteStyle,
    )

    @Test
    fun `off by default`() {
        assertFalse(Settings().separateDarkColors)
    }

    @Test
    fun `off - both modes use the one set`() {
        val s = settings(separate = false)
        assertEquals(lightSet, s.colorChoice(dark = false))
        assertEquals(lightSet, s.colorChoice(dark = true))
    }

    @Test
    fun `on - dark mode uses its own set, light mode the usual one`() {
        val s = settings(separate = true)
        assertEquals(lightSet, s.colorChoice(dark = false))
        assertEquals(darkSet, s.colorChoice(dark = true))
    }
}
