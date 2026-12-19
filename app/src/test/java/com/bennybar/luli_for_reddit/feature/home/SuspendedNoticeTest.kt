package com.bennybar.luli_for_reddit.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuspendedNoticeTest {
    private val now = 1_800_000_000_000L

    @Test fun daysLeftRoundUp() {
        val endsIn2Days5Hours = (now + (2 * 24 + 5) * 3_600_000L) / 1000.0
        assertTrue(SuspendedNotice.text(endsIn2Days5Hours, now).startsWith("This account has 3 days left on its ban."))
    }

    @Test fun theLastDayIsOneDay() {
        val endsInAnHour = (now + 3_600_000L) / 1000.0
        assertTrue(SuspendedNotice.text(endsInAnHour, now).startsWith("This account has 1 day left on its ban."))
        // Already over (Reddit not caught up yet) still reads as the last day, never "0 days".
        assertTrue(SuspendedNotice.text((now - 60_000L) / 1000.0, now).startsWith("This account has 1 day left"))
    }

    @Test fun noEndIsPermanent() {
        assertEquals(
            "This account is permanently suspended. Check your inbox for Reddit's message.",
            SuspendedNotice.text(null, now),
        )
    }
}
