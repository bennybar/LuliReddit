package com.bennybar.luli_for_reddit.feature.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiKeyNoticeTest {
    private val now = 1_800_000_000_000L

    @Test fun showsForAnAccountSignedInWithAnApiKey() {
        assertTrue(ApiKeyNotice.shows("oauth", "alice", hiddenUntilMs = 0, nowMs = now))
    }

    @Test fun notForTheWebsiteSignInOrWithoutAnAccount() {
        assertFalse(ApiKeyNotice.shows("web", "alice", 0, now))
        // Browsing without an account uses a Client ID too, but has no account to move.
        assertFalse(ApiKeyNotice.shows("anon", null, 0, now))
        assertFalse(ApiKeyNotice.shows("oauth", null, 0, now))
        assertFalse(ApiKeyNotice.shows("oauth", "", 0, now))
    }

    @Test fun notNowHidesItUntilItsTimeThenItComesBack() {
        assertFalse(ApiKeyNotice.shows("oauth", "alice", hiddenUntilMs = now + 1, nowMs = now))
        assertTrue(ApiKeyNotice.shows("oauth", "alice", hiddenUntilMs = now, nowMs = now))
    }

    @Test fun signedOutCardShowsWhileBrowsingWithoutAnAccountOutsideItsSnooze() {
        assertTrue(ApiKeyNotice.showsSignedOut(anonymous = true, hiddenUntilMs = 0, nowMs = now))
        assertFalse(ApiKeyNotice.showsSignedOut(anonymous = false, hiddenUntilMs = 0, nowMs = now))
        assertFalse(ApiKeyNotice.showsSignedOut(anonymous = true, hiddenUntilMs = now + 1, nowMs = now))
        assertTrue(ApiKeyNotice.showsSignedOut(anonymous = true, hiddenUntilMs = now, nowMs = now))
    }
}
