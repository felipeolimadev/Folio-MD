package com.felipeserver.nous_readitlater.ui

import com.felipeserver.nous_readitlater.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ManualLinkCaptureTest {
    @Test fun manualCaptureUsesSameOperationForRetryAndReportsOnlyActualOutcome() = runBlocking {
        val calls = mutableListOf<Triple<String, String, Boolean>>()
        val submit: suspend (String, String, Boolean) -> CaptureOutcome = { raw, id, retry ->
            calls += Triple(raw, id, retry)
            if (retry) CaptureOutcome.Saved("persisted") else CaptureOutcome.Failed
        }
        val url = "https://example.com/article?q=important"
        assertEquals(CaptureOutcome.Failed, submitManualLink(" $url ", "operation", false, submit))
        assertEquals(CaptureOutcome.Saved("persisted"), submitManualLink(url, "operation", true, submit))
        assertEquals(listOf(Triple(url, "operation", false), Triple(url, "operation", true)), calls)
    }

    @Test fun invalidUrlsNeverEnterQueueOrBecomePlainText() = runBlocking {
        for (raw in listOf("", "not a URL", "ftp://example.com", "https://user:secret@example.com",
            "https://example.com/a https://example.com/b", "https://example.com/" + "a".repeat(524288))) {
            assertNotNull(validateManualLink(raw))
            assertTrue(runCatching { submitManualLink(raw, "operation", false) { _, _, _ ->
                fail("Invalid input was enqueued")
                CaptureOutcome.Queued
            } }.exceptionOrNull() is IllegalArgumentException)
        }
    }

    @Test fun onlyCommittedResultUsesSavedCopy() {
        assertEquals("Link salvo na biblioteca", manualCaptureConfirmation(CaptureOutcome.Saved("id")))
        assertEquals("Link na fila. Acompanhe em Ajustes > Salvamentos.", manualCaptureConfirmation(CaptureOutcome.Queued))
        assertNull(manualCaptureConfirmation(CaptureOutcome.Failed))
        assertNull(manualCaptureConfirmation(CaptureOutcome.Cancelled))
    }
}
