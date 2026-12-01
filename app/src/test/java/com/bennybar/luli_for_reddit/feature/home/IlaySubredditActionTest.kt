package com.bennybar.luli_for_reddit.feature.home

import org.junit.Assert.assertEquals
import org.junit.Test

/** What's new's r/IlayFR button (#372): Join only when it would join. */
class IlaySubredditActionTest {
    @Test fun joinWhenSignedInAndNotAMember() = assertEquals("Join", ilaySubredditAction(signedIn = true, member = false))

    @Test fun openWhenAlreadyAMember() = assertEquals("Open", ilaySubredditAction(signedIn = true, member = true))

    @Test fun openWhenSignedOut() = assertEquals("Open", ilaySubredditAction(signedIn = false, member = false))
}
