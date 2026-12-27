package com.bennybar.luli_for_reddit.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTest {
    @Test fun locksAgainOnlyAfterAMinuteAway() {
        assertFalse("never left", AppLock.expired(null, 500_000))
        assertFalse(AppLock.expired(100_000, 159_999))
        assertTrue(AppLock.expired(100_000, 160_000))
    }
}
