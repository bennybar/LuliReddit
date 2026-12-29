package com.bennybar.luli_for_reddit.feature.feed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Port of test/swipe_actions_test.dart, against the gesture's state machine. */
class SwipeActionsTest {
    /** Drags [dx] px in small steps (like a finger), releases, and returns what fired. */
    private fun swipe(rtl: Boolean, dx: Float, endSide: Boolean = true): List<String> {
        val fired = mutableListOf<String>()
        val t = SwipeTracker(threshold = 64f, maxDrag = 110f)
        val steps = 12
        repeat(steps) { t.update(dx / steps, rtl, hasStart = true, hasEnd = endSide) }
        when (t.release(rtl)) {
            SwipeTracker.Side.START -> fired.add("start")
            SwipeTracker.Side.END -> if (endSide) fired.add("end")
            null -> {}
        }
        return fired
    }

    @Test
    fun ltrRightIsStartLeftIsEnd() {
        assertEquals(listOf("start"), swipe(rtl = false, dx = 120f))
        assertEquals(listOf("end"), swipe(rtl = false, dx = -120f))
    }

    @Test
    fun rtlMirrorsTheDirections() {
        assertEquals(listOf("start"), swipe(rtl = true, dx = -120f))
        assertEquals(listOf("end"), swipe(rtl = true, dx = 120f))
    }

    @Test
    fun aSideWithNoActionDoesNothing() {
        assertEquals(emptyList<String>(), swipe(rtl = false, dx = -120f, endSide = false))
    }

    @Test
    fun jerkedBackPastItsStartTheRowIsHome() {
        val t = SwipeTracker(threshold = 64f, maxDrag = 110f)
        t.update(-100f, rtl = false, hasStart = false, hasEnd = true)
        t.update(130f, rtl = false, hasStart = false, hasEnd = true)
        assertEquals(0f, t.dx)
        assertEquals(null, t.release(rtl = false))
    }

    @Test
    fun onlyTheRowsEitherSideComeAlong() { // #543
        val group = SwipeGroup(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined))
        val row = SwipePlace(group, 1, 4, "today")
        assertTrue(row.isBeside(SwipePlace(group, 0, 4, "today")))
        assertTrue(row.isBeside(SwipePlace(group, 2, 4, "today")))
        assertFalse(row.isBeside(row))
        assertFalse(row.isBeside(SwipePlace(group, 3, 4, "today")))
        assertFalse(row.isBeside(SwipePlace(group, 0, 4, "earlier")))
    }

    @Test
    fun aShortDragDoesNotFire() {
        assertEquals(emptyList<String>(), swipe(rtl = false, dx = 40f))
    }

    @Test
    fun crossingTheThresholdTicksOnce() {
        val t = SwipeTracker(threshold = 64f, maxDrag = 110f)
        val ticks = (1..20).count { t.update(10f, rtl = false, hasStart = true, hasEnd = true) }
        assertEquals(1, ticks)
        assertEquals(110f, t.dx) // clamped to the max drag
    }

    @Test
    fun onlyAClearlySidewaysDragIsASwipe() { // #82
        assertTrue(isSwipeDrag(8f, 0f))
        assertTrue(isSwipeDrag(-8f, 3f)) // ~21°, either way
        assertFalse(isSwipeDrag(6f, 6f)) // a thumb's diagonal scroll
        assertFalse(isSwipeDrag(7f, 4f)) // ~30°: still the list's
        assertFalse(isSwipeDrag(1f, -8f))
        assertFalse(isSwipeDrag(0f, 0f))
    }
}
