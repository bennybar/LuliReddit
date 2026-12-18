package com.bennybar.luli_for_reddit.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which token answers mean Reddit ended sign-in-free access for the saved Client ID. */
class AuthRepositoryTest {
    @Test fun refusedClientIdCountsAsAccessEnded() {
        assertTrue(AuthRepository.clientIdRejected(401, null))
        assertTrue(AuthRepository.clientIdRejected(403, null))
        assertTrue(AuthRepository.clientIdRejected(400, "invalid_client"))
        assertTrue(AuthRepository.clientIdRejected(200, "unauthorized_client"))
    }

    @Test fun transientErrorsDoNot() {
        assertFalse(AuthRepository.clientIdRejected(200, null))
        assertFalse(AuthRepository.clientIdRejected(429, null))
        assertFalse(AuthRepository.clientIdRejected(500, null))
        assertFalse(AuthRepository.clientIdRejected(502, null))
        assertFalse(AuthRepository.clientIdRejected(503, null))
        assertFalse(AuthRepository.clientIdRejected(400, "invalid_grant"))
    }
}
