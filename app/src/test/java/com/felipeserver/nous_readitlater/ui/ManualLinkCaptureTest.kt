package com.felipeserver.nous_readitlater.ui

import com.felipeserver.nous_readitlater.*
import com.felipeserver.nous_readitlater.data.CaptureBatch
import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.github.takahirom.roborazzi.*
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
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

    @Test fun batchRejectsInvalidOrOversizedInputAndDeduplicatesNormalizedUrls() {
        val valid = "https://example.com/a\n\nhttps://example.com/b\nhttps://example.com/x/../a"
        assertTrue(isBatchEntry(valid))
        assertNull(validateManualEntry(valid))
        assertEquals(listOf("https://example.com/a", "https://example.com/b"), CaptureBatch.urls(valid))
        assertNotNull(validateManualEntry("https://example.com/a\nnot a URL"))
        assertNotNull(validateManualEntry("https://example.com/a\nhttps://u:p@example.com/b"))
        assertNotNull(validateManualEntry((1..21).joinToString("\n") { "https://example.com/$it" }))
        assertNotNull(validateManualEntry("https://example.com/a\nhttps://example.com/" + "x".repeat(65536)))
        assertEquals("2 links registrados. Acompanhe em Ajustes > Salvamentos.", batchCaptureConfirmation(2))
    }

    @Test fun onlyCommittedResultUsesSavedCopy() {
        assertEquals("Link salvo na biblioteca", manualCaptureConfirmation(CaptureOutcome.Saved("id")))
        assertEquals("Link na fila. Acompanhe em Ajustes > Salvamentos.", manualCaptureConfirmation(CaptureOutcome.Queued))
        assertNull(manualCaptureConfirmation(CaptureOutcome.Failed))
        assertNull(manualCaptureConfirmation(CaptureOutcome.Rejected(com.felipeserver.nous_readitlater.data.CaptureFailureCode.AccessRequired)))
        assertNull(manualCaptureConfirmation(CaptureOutcome.Cancelled))
    }
}


@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h700dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ManualLinkBatchPreviewTest {
    @get:Rule val compose = createComposeRule()
    @Test fun light() = exercise(false, "light")
    @Test fun dark() = exercise(true, "dark")

    private fun exercise(dark: Boolean, suffix: String) {
        var submits = 0
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).testTag("batch-preview")) {
                    ManualLinkSheetContent("https://example.com/one\nhttps://example.com/two",
                        {}, null, false, {}, { submits++ })
                }
            }
        }
        compose.onNodeWithText("Adicionar links").assertIsDisplayed()
        compose.onNodeWithText("Um link ou até 20 URLs, uma por linha.").assertIsDisplayed()
        compose.onNodeWithText("Registrar lote").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, submits) }
        val file = File("build/outputs/roborazzi/previews/manual-link-batch-$suffix.png").absoluteFile
        requireNotNull(file.parentFile).mkdirs()
        compose.onNodeWithTag("batch-preview").captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
    }

    @Test fun failureLight() = failurePreview(false, "light")
    @Test fun failureDark() = failurePreview(true, "dark")

    private fun failurePreview(dark: Boolean, suffix: String) {
        val guidance = captureFailureGuidance(com.felipeserver.nous_readitlater.data.CaptureFailureCode.BrowserRequired)
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).testTag("manual-failure-preview")) {
                    ManualLinkSheetContent("https://example.com/article", {}, guidance, false, {}, {})
                }
            }
        }
        compose.onNodeWithText(guidance).assertIsDisplayed()
        val file = File("build/outputs/roborazzi/previews/manual-link-browser-required-$suffix.png").absoluteFile
        requireNotNull(file.parentFile).mkdirs()
        compose.onNodeWithTag("manual-failure-preview").captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
    }

}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h700dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FolioBottomSheetLayoutPreviewTest {
    @get:Rule val compose = createComposeRule()

    @Test fun shortManualLinkSheetWrapsContentInLightTheme() = exercise(false, "light")
    @Test fun shortManualLinkSheetWrapsContentInDarkTheme() = exercise(true, "dark")

    private fun exercise(dark: Boolean, suffix: String) {
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).testTag("sheet-root")) {
                    FolioBottomSheet(onDismiss = {}) {
                        ManualLinkSheetContent("https://example.com/article", {}, null, false, {}, {})
                    }
                }
            }
        }
        compose.waitForIdle()
        val rootHeight = compose.onNodeWithTag("sheet-root").fetchSemanticsNode().boundsInRoot.height
        val sheetHeight = compose.onNodeWithTag("folio-bottom-sheet-content").fetchSemanticsNode().boundsInRoot.height
        assertTrue("Short sheets should wrap content, not occupy 86% of the screen (sheet=$sheetHeight, root=$rootHeight)", sheetHeight < rootHeight * .7f)
        val file = File("build/outputs/roborazzi/previews/manual-link-sheet-wrap-$suffix.png").absoluteFile
        requireNotNull(file.parentFile).mkdirs()
        compose.onNodeWithTag("sheet-root").captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
    }
}

