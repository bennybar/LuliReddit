package com.bennybar.luli_for_reddit.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/** Where a dragged settings row lands (#556). */
class ReorderGroupTest {
    private val rows = listOf(100, 60, 60, 100)

    @Test fun landsPastANeighbourOnceHalfOfItIsCovered() {
        assertEquals(0, dropIndex(0, 30f, rows, 2f))
        assertEquals(1, dropIndex(0, 32f, rows, 2f))
        assertEquals(2, dropIndex(0, 94f, rows, 2f))
        assertEquals(3, dropIndex(3, -30f, rows, 2f))
        assertEquals(2, dropIndex(3, -32f, rows, 2f))
    }

    @Test fun staysInTheList() {
        assertEquals(3, dropIndex(1, 9_000f, rows, 2f))
        assertEquals(0, dropIndex(2, -9_000f, rows, 2f))
    }

    @Test fun moves() {
        assertEquals(listOf("b", "c", "a"), listOf("a", "b", "c").moved(0, 2))
        assertEquals(listOf("c", "a", "b"), listOf("a", "b", "c").moved(2, 0))
    }
}
