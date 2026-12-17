package com.felipeserver.nous_readitlater.sync

import org.junit.Assert.*
import org.junit.Test

class DriveConsentAttemptTest {
    private val account = DriveAccount("subject-1", "reader@example.test")

    @Test fun callbackMustMatchAttemptAccountAndSessionSnapshot() {
        val attempt = DriveConsentAttempt("nonce-1", account, "subject-1", 9L)
        assertTrue(attempt.isCurrent("nonce-1", "subject-1", 9L))
        assertFalse(attempt.isCurrent("nonce-2", "subject-1", 9L))
        assertFalse(attempt.isCurrent("nonce-1", "subject-2", 9L))
        assertFalse(attempt.isCurrent("nonce-1", "subject-1", 10L))
        assertFalse(attempt.isCurrent("", "subject-1", 9L))
    }

    @Test fun firstConnectionAttemptRequiresNoPreviouslyActiveAccount() {
        val attempt = DriveConsentAttempt("nonce", account, null, 0L)
        assertTrue(attempt.isCurrent("nonce", null, 0L))
        assertFalse(attempt.isCurrent("nonce", account.id, 0L))
    }
}
