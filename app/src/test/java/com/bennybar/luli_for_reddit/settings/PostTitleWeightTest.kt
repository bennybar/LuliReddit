package com.bennybar.luli_for_reddit.settings

import androidx.compose.ui.text.font.FontWeight
import com.bennybar.luli_for_reddit.ui.theme.postTitleWeight
import org.junit.Assert.assertEquals
import org.junit.Test

/** Settings › Appearance › Post titles (#378): each style's own weight, or one for all. */
class PostTitleWeightTest {
    @Test
    fun `each style keeps its own weight by default`() {
        assertEquals(0, Settings().postTitleWeight)
        assertEquals(FontWeight.Bold, postTitleWeight(0, FontWeight.Bold))
        assertEquals(FontWeight.Normal, postTitleWeight(0, FontWeight.Normal))
    }

    @Test
    fun `bold makes the regular post page bold and keeps cards' own bold`() {
        assertEquals(FontWeight.SemiBold, postTitleWeight(1, FontWeight.Normal))
        assertEquals(FontWeight.SemiBold, postTitleWeight(1, FontWeight.Medium))
        assertEquals(FontWeight.Bold, postTitleWeight(1, FontWeight.Bold))
    }

    @Test
    fun `regular makes every title regular`() {
        assertEquals(FontWeight.Normal, postTitleWeight(2, FontWeight.Bold))
        assertEquals(FontWeight.Normal, postTitleWeight(2, FontWeight.SemiBold))
    }
}
