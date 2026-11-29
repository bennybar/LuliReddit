package com.bennybar.luli_for_reddit.feature.post

import org.junit.Assert.assertEquals
import org.junit.Test

/** #339: only the rows beside the swiped one round their corners, and only while it's out. */
class SwipeDetachStateTest {
    @Test
    fun `only the swiped row reports how far it is out`() {
        val s = SwipeDetachState()
        assertEquals(0f, s.of("t1_a"), 0f)
        s.set("t1_a", 0.6f)
        assertEquals(0.6f, s.of("t1_a"), 0f)
        assertEquals(0f, s.of("t1_b"), 0f)
        assertEquals(0f, s.of(null), 0f)
    }

    @Test
    fun `back in place clears it, but not another row's swipe`() {
        val s = SwipeDetachState()
        s.set("t1_a", 1f)
        s.set("t1_b", 0.5f) // a new swipe takes over
        s.set("t1_a", 0f) // the old one finishing doesn't clear the new one
        assertEquals(0.5f, s.of("t1_b"), 0f)
        s.set("t1_b", 0f)
        assertEquals(0f, s.of("t1_b"), 0f)
    }
}
