package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DriveSyncSessionTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun sessionIdentityRejectsOldGenerationEvenForSameAccount() {
        val old = DriveSessionIdentity("subject", 41L)
        assertTrue(old.matches("subject", 41L))
        assertFalse(old.matches("subject", 42L))
        assertFalse(old.matches("another-subject", 41L))
    }

    @Test fun generationIsMonotonicAndFailsClosedAtInvalidValues() {
        assertEquals(1L, DriveSessionGeneration.next(0L))
        assertEquals(42L, DriveSessionGeneration.next(41L))
        assertTrue(runCatching { DriveSessionGeneration.next(Long.MAX_VALUE) }.isFailure)
        assertTrue(runCatching { DriveSessionGeneration.next(-1L) }.isFailure)
    }

    @Test fun staleWorkerCannotOverwriteOrExposeNewSessionStatusAndProgress() {
        val prefs = context.getSharedPreferences("drive_sync_session", Context.MODE_PRIVATE)
        try {
            prefs.edit().clear()
                .putLong("generation", 12L)
                .putString("subject", "account")
                .putString("email", "reader@example.test")
                .putString("status:account", "ready")
                .putLong("status_generation:account", 12L)
                .putInt("download_completed:account", 7)
                .putLong("progress_generation:account", 12L)
                .commit()

            DriveSyncSession.markStatus(context, "account", 11L, "retrying", "FOLIO-SYNC-OLD")
            DriveSyncSession.markDownloadProgress(context, "account", 11L, DriveDownloadProgress(null, 99))
            assertEquals("ready", DriveSyncSession.status(context, "account").first)
            assertEquals(7, DriveSyncSession.downloadProgress(context, "account")?.completed)

            prefs.edit().putLong("generation", 13L).commit()
            assertEquals(null to null, DriveSyncSession.status(context, "account"))
            assertNull(DriveSyncSession.downloadProgress(context, "account"))
        } finally {
            prefs.edit().clear().commit()
        }
    }
}
