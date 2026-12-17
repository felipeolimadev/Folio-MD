package com.felipeserver.nous_readitlater.sync

import android.app.Application
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Status
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import kotlinx.coroutines.CancellationException
import org.junit.Assert.*
import org.junit.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DriveWorkerFailurePolicyTest {
    @Test fun retriesNetworkQuotaAndServerFailuresWithoutRawMessages() {
        val cases = listOf(
            IOException("private URL"),
            DriveAuthorizationException(403, "private payload", "rateLimitExceeded"),
            DriveApiException(429, "private payload"),
            DriveApiException(503, "private payload"),
        )
        for (error in cases) {
            val failure = DriveWorkerFailurePolicy.classify(error)
            assertTrue(failure.retry)
            assertEquals("retrying", failure.status)
            assertFalse(failure.code.contains("private"))
        }
    }

    @Test fun distinguishesAuthFromOtherForbiddenAndNeverCopiesUnknownReason() {
        assertEquals("needs_consent", DriveWorkerFailurePolicy.classify(DriveAuthorizationException(401, "secret")).status)
        assertEquals("needs_consent", DriveWorkerFailurePolicy.classify(DriveAuthorizationException(403, "secret", "insufficientPermissions")).status)
        val forbidden = DriveWorkerFailurePolicy.classify(DriveAuthorizationException(403, "secret", "arbitrary sensitive detail"))
        assertEquals(DriveWorkerFailure("error", "HTTP-403", false), forbidden)
        assertEquals("UNEXPECTED", DriveWorkerFailurePolicy.classify(IllegalStateException("secret")).code)
        assertEquals("needs_consent", DriveWorkerFailurePolicy.classify(SecurityException("secret")).status)
    }

    @Test fun cancellationIsNeverConvertedToFailure() {
        val cancelled = CancellationException("cancelled")
        assertSame(cancelled, runCatching { DriveWorkerFailurePolicy.classify(cancelled) }.exceptionOrNull())
    }

    @Test fun googleAuthorizationStatusesDistinguishNetworkConsentAndConfiguration() {
        for (status in listOf(7, 8, 14, 15)) {
            assertTrue(DriveWorkerFailurePolicy.classify(ApiException(Status(status))).retry)
        }
        for (status in listOf(4, 6)) {
            assertEquals("needs_consent", DriveWorkerFailurePolicy.classify(ApiException(Status(status))).status)
        }
        assertEquals("GOOGLE-10-CONFIG", DriveWorkerFailurePolicy.classify(ApiException(Status(10))).code)
    }

}
