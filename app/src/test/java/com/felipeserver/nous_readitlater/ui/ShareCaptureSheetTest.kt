package com.felipeserver.nous_readitlater.ui

import android.app.Application
import android.content.Intent
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.*
import com.github.takahirom.roborazzi.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import com.felipeserver.nous_readitlater.data.CaptureQueueEntry
import com.felipeserver.nous_readitlater.data.CaptureStage
import com.felipeserver.nous_readitlater.data.CaptureFailureCode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w393dp-h700dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareCaptureSheetTest {
    @get:Rule val compose = createComposeRule()

    @Test fun light() = exercise(false, "light")
    @Test fun dark() = exercise(true, "dark")

    @Test fun confirmationBudgetSurvivesRecreationAndHonorsAccessibility() {
        val completion = ShareCaptureCompletion()
        val original = completion.beginVisible(1000L, 500)
        assertEquals(2000L, original.remainingMillis)
        completion.endVisible(original, 1800L)
        val resumed = completion.beginVisible(5000L, 2000)
        assertEquals(1200L, resumed.remainingMillis)
        completion.endVisible(resumed, 6200L)
        assertEquals(0L, completion.beginVisible(7000L, 2000).remainingMillis)

        val accessible = ShareCaptureCompletion()
        val first = accessible.beginVisible(1000L, 10000)
        assertEquals(10000L, first.remainingMillis)
        accessible.endVisible(first, 2000L)
        assertEquals(9000L, accessible.beginVisible(9000L, 2000).remainingMillis)
    }

    @Test fun successWaveClaimIsOneShotAndRestorable() {
        val first = ShareCaptureCompletion()
        val second = ShareCaptureCompletion()
        assertTrue(first.claimSuccessWave())
        assertTrue(!first.claimSuccessWave())
        assertTrue(first.hasClaimedWave())
        assertTrue(!ShareCaptureCompletion(first.hasClaimedWave()).claimSuccessWave())
        assertTrue(second.claimSuccessWave())
        val closed = ShareCaptureCompletion()
        assertTrue(closed.tryFinish())
        assertTrue(!closed.claimSuccessWave())
    }

    @Test fun staleVisibilityObserverCannotPauseReplacement() {
        val completion = ShareCaptureCompletion()
        val original = completion.beginVisible(1000L, 2000)
        val replacement = completion.beginVisible(1500L, 2000)
        assertEquals(1500L, replacement.remainingMillis)
        assertTrue(!completion.tryFinish(original))
        completion.endVisible(original, 1700L) // cancellation from old configuration
        completion.endVisible(replacement, 2100L)
        assertTrue(!completion.tryFinish(replacement)) // paused observer cannot finish
        val resumed = completion.beginVisible(9000L, 2000)
        assertEquals(900L, resumed.remainingMillis)
        assertTrue(completion.tryFinish(resumed))
        assertTrue(!completion.tryFinish())
    }

    @Test fun timeoutAndTapCanCompleteOnlyOnceAndSeparateCapturesAreIndependent() {
        val first = ShareCaptureCompletion()
        val second = ShareCaptureCompletion()
        val firstWindow = first.beginVisible(1000L, 2000)
        val secondWindow = second.beginVisible(1500L, 2000)
        first.endVisible(firstWindow, 1500L)
        second.endVisible(secondWindow, 2000L)
        assertEquals(1500L, first.beginVisible(9000L, 2000).remainingMillis)
        assertEquals(1500L, second.beginVisible(12000L, 2000).remainingMillis)
        assertTrue(first.tryFinish())
        assertTrue(!first.tryFinish())
        assertTrue(second.tryFinish())
        assertTrue(!second.tryFinish())
    }

    private class ControlledCapture {
        val inputs = mutableListOf<String>()
        val pending = mutableListOf<CompletableDeferred<String>>()

        suspend fun save(text: String): String {
            inputs += text
            val result = CompletableDeferred<String>()
            pending += result
            return result.await()
        }
    }

    private fun drainMain() = shadowOf(Looper.getMainLooper()).idle()

    @Test fun successWaitsForRepositoryAndRepeatedStartCannotDuplicateCapture() {
        val capture = ControlledCapture()
        val model = ShareCaptureViewModel(capture::save)
        val raw = "https://example.com/article"
        model.start(raw, "Editorial")
        model.start("https://example.com/other", null)
        model.retry()
        drainMain()
        assertEquals(listOf(raw), capture.inputs)
        assertTrue(model.state.value is ShareCaptureState.Saving)
        assertEquals("example.com", model.state.value.presentation.source)
        capture.pending.single().complete("committed-id")
        drainMain()
        val saved = model.state.value as ShareCaptureState.Saved
        assertEquals("committed-id", saved.articleId)
        assertEquals("Editorial", saved.presentation.title)
        model.retry()
        model.start(raw, null)
        drainMain()
        assertEquals(1, capture.inputs.size)
    }

    @Test fun repositoryFailureRemainsRetryableAndRetryCannotRunTwice() {
        val capture = ControlledCapture()
        val model = ShareCaptureViewModel(capture::save)
        val raw = "https://example.com/retry"
        model.start(raw, null)
        drainMain()
        capture.pending.single().completeExceptionally(IllegalStateException("network"))
        drainMain()
        val failed = model.state.value as ShareCaptureState.Failed
        assertTrue(failed.canRetry)
        model.retry()
        model.retry()
        drainMain()
        assertEquals(listOf(raw, raw), capture.inputs)
        assertTrue(model.state.value is ShareCaptureState.Saving)
        capture.pending.last().complete("retry-id")
        drainMain()
        assertEquals("retry-id", (model.state.value as ShareCaptureState.Saved).articleId)
    }

    @Test fun simultaneousViewModelsDoNotShareResultsOrRetryPayload() {
        val capture = ControlledCapture()
        val first = ShareCaptureViewModel(capture::save)
        val second = ShareCaptureViewModel(capture::save)
        first.start("First text", null)
        second.start("Second text", null)
        drainMain()
        assertEquals(listOf("First text", "Second text"), capture.inputs)
        capture.pending[1].complete("second")
        drainMain()
        assertTrue(first.state.value is ShareCaptureState.Saving)
        assertEquals("second", (second.state.value as ShareCaptureState.Saved).articleId)
        capture.pending[0].complete("first")
        drainMain()
        assertEquals("first", (first.state.value as ShareCaptureState.Saved).articleId)
        assertEquals("second", (second.state.value as ShareCaptureState.Saved).articleId)
    }

    @Test fun invalidOrOversizedInputNeverInvokesRepository() {
        val capture = ControlledCapture()
        for (raw in listOf(null, "   ", "x".repeat(1_000_001))) {
            val model = ShareCaptureViewModel(capture::save)
            model.start(raw, null)
            drainMain()
            assertTrue(!(model.state.value as ShareCaptureState.Failed).canRetry)
            model.retry()
            drainMain()
        }
        assertTrue(capture.inputs.isEmpty())
    }

    @Test fun cancelledRepositoryOperationDoesNotReportFalseSuccessOrRetryableError() {
        val capture = ControlledCapture()
        val model = ShareCaptureViewModel(capture::save)
        model.start("Cancelled text", null)
        drainMain()
        capture.pending.single().completeExceptionally(CancellationException("cancelled"))
        drainMain()
        assertTrue(model.state.value is ShareCaptureState.Saving)
        model.retry()
        drainMain()
        assertEquals(1, capture.inputs.size)
    }

    @Test fun queuedOutcomeNeverReportsArticleSavedOrInvokesDirectCapture() {
        var attempts = 0
        val model = ShareCaptureViewModel(
            captureContent = { error("must use durable path") },
            queuedCapture = { _, _, _, _ -> attempts++; CaptureOutcome.Queued },
        )
        model.start("https://example.com/offline", null)
        drainMain()
        assertTrue(model.state.value is ShareCaptureState.Queued)
        model.retry()
        drainMain()
        assertEquals(1, attempts)
    }

    @Test fun durableRetryUsesSameOperationIdAndOnlyOneRetry() {
        val calls = mutableListOf<Pair<String, Boolean>>()
        val result = CompletableDeferred<CaptureOutcome>()
        val model = ShareCaptureViewModel(
            captureContent = { error("must use durable path") },
            queuedCapture = { _, id, retry, _ ->
                calls += id to retry
                if (retry) result.await() else CaptureOutcome.Failed
            },
            operationId = "stable-operation",
        )
        model.start("https://example.com/retry", null)
        drainMain()
        assertTrue(model.state.value is ShareCaptureState.Failed)
        model.retry()
        model.retry()
        drainMain()
        assertEquals(listOf("stable-operation" to false, "stable-operation" to true), calls)
        assertTrue(model.state.value is ShareCaptureState.Saving)
        result.complete(CaptureOutcome.Saved("persisted-id"))
        drainMain()
        assertEquals("persisted-id", (model.state.value as ShareCaptureState.Saved).articleId)
    }

    @Test fun oversizedQueuePayloadKeepsExistingDirectCaptureWithoutTruncation() {
        val raw = "é".repeat(300_000)
        var received: String? = null
        val model = ShareCaptureViewModel(
            captureContent = { received = it; "direct-id" },
            queuedCapture = { _, _, _, _ -> error("oversized payload must not enter queue") },
        )
        model.start(raw, null)
        drainMain()
        assertEquals(raw, received)
        assertEquals("direct-id", (model.state.value as ShareCaptureState.Saved).articleId)
    }

    @Test fun journalOutcomeDistinguishesCommitFailureCancellationAndTimeout() = runBlocking {
        val row = CaptureQueueEntry("operation", "text", "pending", 0L)
        assertEquals(CaptureOutcome.Saved("article"), awaitCaptureOutcome(flowOf(row.copy(status = "saved", articleId = "article"))))
        assertEquals(CaptureOutcome.Failed, awaitCaptureOutcome(flowOf(row.copy(status = "saved"))))
        assertEquals(CaptureOutcome.Failed, awaitCaptureOutcome(flowOf(row.copy(status = "failed"))))
        assertEquals(CaptureOutcome.Rejected(CaptureFailureCode.BrowserRequired),
            awaitCaptureOutcome(flowOf(row.copy(status = "failed", failureCode = "browser_required"))))
        assertEquals(CaptureOutcome.Failed,
            awaitCaptureOutcome(flowOf(row.copy(status = "failed", failureCode = "unknown"))))
        assertEquals(CaptureOutcome.Failed, awaitCaptureOutcome(flowOf(null)))
        assertEquals(CaptureOutcome.Cancelled, awaitCaptureOutcome(flowOf(row.copy(status = "cancelled"))))
        assertEquals(CaptureOutcome.Queued, awaitCaptureOutcome(flowOf(row), waitMillis = 0))
    }

    @Test fun journalStagesAreNotTerminalAndFollowActualEmissions() = runBlocking {
        val row = CaptureQueueEntry("operation", "text", "pending", 0L)
        val seen = mutableListOf<CaptureStage>()
        val result = awaitCaptureOutcome(flowOf(
            row, row.copy(status = "downloading"), row.copy(status = "extracting"),
            row.copy(status = "persisting"), row.copy(status = "saved", articleId = "article"),
        ), onStage = { seen += it })
        assertEquals(listOf(CaptureStage.Waiting, CaptureStage.Downloading,
            CaptureStage.Extracting, CaptureStage.Persisting), seen)
        assertEquals(CaptureOutcome.Saved("article"), result)
    }

    @Test fun explicitSharedBatchRegistersAllLinksAndNeverClaimsArticleSaved() {
        val raw = "https://example.com/one\nhttps://example.com/two"
        val calls = mutableListOf<Pair<String, String>>()
        val model = ShareCaptureViewModel(
            captureContent = { error("batch must not fall back to single capture") },
            queuedCapture = { _, _, _, _ -> error("batch must not use single capture") },
            operationId = "batch-id",
            batchCapture = { value, id ->
                calls += value to id
                if (calls.size == 1) throw IllegalStateException("registration interrupted")
                2
            },
        )
        model.start(raw, null)
        drainMain()
        assertTrue(model.state.value is ShareCaptureState.Failed)
        model.retry()
        drainMain()
        val queued = model.state.value as ShareCaptureState.Queued
        assertEquals(2, queued.batchCount)
        assertEquals(listOf(raw to "batch-id", raw to "batch-id"), calls)
        model.retry()
        drainMain()
        assertEquals(2, calls.size)
    }

    @Test fun invalidSharedUrlListIsNotSilentlyTruncated() {
        val model = ShareCaptureViewModel(
            captureContent = { error("invalid list must not capture") },
            queuedCapture = { _, _, _, _ -> error("invalid list must not capture") },
            batchCapture = { _, _ -> error("invalid list must not register") },
        )
        model.start("https://example.com/ok\nhttps://user:pass@example.com/private", null)
        drainMain()
        val failed = model.state.value as ShareCaptureState.Failed
        assertTrue(!failed.canRetry)
    }

    @Test fun ordinaryProseAndSingleUrlRetainExistingCapturePath() {
        val calls = mutableListOf<String>()
        val input = "Nota de leitura\nhttps://example.com/a\nhttps://example.com/b"
        assertTrue(!isSharedUrlBatch(input))
        assertTrue(!isSharedUrlBatch("https://example.com/a"))
        val model = ShareCaptureViewModel(
            captureContent = { error("use durable single path") },
            queuedCapture = { raw, _, _, _ -> calls += raw; CaptureOutcome.Queued },
            batchCapture = { _, _ -> error("prose is not an explicit batch") },
        )
        model.start(input, null)
        drainMain()
        assertEquals(listOf(input), calls)
        assertEquals(null, (model.state.value as ShareCaptureState.Queued).batchCount)
    }

    @Test fun captureFeedbackQualityIsIndependentOfGlassProfile() {
        val quality = com.nous.designsystem.ui.glass.GlassPerformanceProfile.Quality
        val adaptive = com.nous.designsystem.ui.glass.GlassPerformanceProfile.Adaptive
        val economy = com.nous.designsystem.ui.glass.GlassPerformanceProfile.Performance
        assertEquals(quality, captureFeedbackPerformance(adaptive))
        assertEquals(quality, captureFeedbackPerformance(quality))
        assertEquals(quality, captureFeedbackPerformance(economy))
    }

    @Test fun captureStyleDefaultAndConfirmationBudget() {
        assertEquals(FolioCaptureEffectStyle.Reference, FolioCaptureEffectStyle.parse(null))
        assertEquals(FolioCaptureEffectStyle.Reference, FolioCaptureEffectStyle.parse("unknown"))
        assertEquals(FolioCaptureEffectStyle.Elegant, FolioCaptureEffectStyle.parse("Elegant"))
        assertEquals(4180, captureConfirmationMillis(FolioCaptureEffectStyle.Reference, true, false))
        assertEquals(2000, captureConfirmationMillis(FolioCaptureEffectStyle.Reference, false, false))
        assertEquals(2000, captureConfirmationMillis(FolioCaptureEffectStyle.Reference, true, true))
        assertEquals(1150, captureConfirmationMillis(FolioCaptureEffectStyle.Elegant, true, false))
        assertEquals(3450, captureConfirmationMillis(FolioCaptureEffectStyle.Elegant, true, false, 3f))
        assertEquals(2000, captureConfirmationMillis(FolioCaptureEffectStyle.Elegant, true, true, 3f))
        assertEquals(2000, captureConfirmationMillis(FolioCaptureEffectStyle.Elegant, false, false, 3f))
    }

    @Test fun animatedConfirmationHasNoExtraDwellButHonorsAccessibleTimeout() {
        val base = captureConfirmationMillis(FolioCaptureEffectStyle.Elegant, true, false)
        val completion = ShareCaptureCompletion()
        val window = completion.beginVisible(1000L, base, minimumMillis = base)
        assertEquals(1150L, window.remainingMillis)
        completion.endVisible(window, 1450L)
        assertEquals(700L, completion.beginVisible(9000L, base, minimumMillis = base).remainingMillis)
        val accessible = ShareCaptureCompletion()
        assertEquals(8000L, accessible.beginVisible(1000L, 8000, minimumMillis = base).remainingMillis)
    }

    @Test fun restoredSuccessKeepsSuccessContentAndActionWithoutReplayingWave() {
        var opened: String? = null
        var settled = 0
        compose.setContent {
            FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
                ShareOverlayContent(ShareCaptureState.Saved("restored", CapturePresentation()),
                    onRetry = {}, onClose = {}, onOpen = { opened = it }, waveEventId = 123L,
                    playSuccessWave = false, onMorphComplete = { settled++ })
            }
        }
        compose.onNodeWithText("Artigo salvo", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Na fila de salvamento").assertDoesNotExist()
        compose.onNodeWithTag("share-capture-card").assertHasClickAction().performClick()
        compose.runOnIdle { assertEquals("restored", opened); assertEquals(1, settled) }
    }

    private fun exercise(dark: Boolean, suffix: String) {
        val metadata = CapturePresentation("Neuralink and the Brain’s Magical Future", "waitbutwhy.com", 18)
        val state = mutableStateOf<ShareCaptureState>(ShareCaptureState.Saving(metadata.copy(minutes = null)))
        var opened: String? = null
        var retries = 0
        var closes = 0
        compose.setContent {
            FolioTheme(darkTheme = dark, reduceTransparency = true, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas).testTag("capture-preview")) {
                    ShareOverlayContent(state.value, { retries++ }, { closes++ }, { opened = it }, waveEventId = 1L)
                }
            }
        }
        fun capture(name: String) {
            val file = File("build/outputs/roborazzi/previews/share-capture-$name-$suffix.png").absoluteFile
            requireNotNull(file.parentFile).mkdirs()
            compose.onNodeWithTag("capture-preview").captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
        }
        val card = compose.onNodeWithTag("share-capture-card")
        fun height() = card.getUnclippedBoundsInRoot().let { it.bottom - it.top }
        compose.onNodeWithText("Salvando no Folio", useUnmergedTree = true).assertIsDisplayed()
        assertTrue("Saving must not cover the screen", height() < 340.dp)
        card.assertHasNoClickAction()
        capture("saving")
        for (stage in listOf(CaptureStage.Downloading, CaptureStage.Extracting, CaptureStage.Persisting)) {
            compose.runOnIdle { state.value = ShareCaptureState.Saving(metadata, stage) }
            compose.onNodeWithText(stage.label, useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText("Artigo salvo").assertDoesNotExist()
        }
        capture("persisting")
        val savingHeight = height()
        val savingBottom = card.getUnclippedBoundsInRoot().bottom
        compose.runOnIdle { state.value = ShareCaptureState.Saved("saved-id", metadata) }
        compose.onNodeWithText("Abrir agora").assertDoesNotExist()
        compose.onNodeWithText("Ver biblioteca").assertDoesNotExist()
        compose.onNodeWithText("Fechar").assertDoesNotExist()
        compose.onNodeWithText("Toque para abrir", useUnmergedTree = true).assertIsDisplayed()
        assertTrue("Success must contract immediately", height() < savingHeight)
        assertEquals("Bottom anchor must remain fixed", savingBottom.value, card.getUnclippedBoundsInRoot().bottom.value, 1f)
        card.assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        assertTrue("Confirmation touch target is at least 48dp high", height() >= 48.dp)
        capture("compact")
        // Tap inside the capsule padding, outside the old clickable Row.
        card.performTouchInput { click(Offset(8.dp.toPx(), center.y)) }
        compose.runOnIdle { assertEquals("saved-id", opened); assertEquals(0, closes) }
        compose.runOnIdle { state.value = ShareCaptureState.Queued(metadata) }
        compose.onNodeWithText("Na fila de salvamento", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Processamento em segundo plano", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Artigo salvo").assertDoesNotExist()
        card.assertHasNoClickAction()
        assertTrue("Queued confirmation must be compact", height() < savingHeight)
        capture("queued")
        compose.runOnIdle { state.value = ShareCaptureState.Queued(
            CapturePresentation("3 links compartilhados", "Lista de links"), batchCount = 3) }
        compose.onNodeWithText("3 links registrados", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Acompanhe em Ajustes", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Artigo salvo").assertDoesNotExist()
        card.assertHasNoClickAction()
        capture("batch")

        compose.runOnIdle { state.value = ShareCaptureState.Failed("Confira sua conexão e tente novamente.", presentation = metadata) }
        card.assertHasNoClickAction()
        compose.onNodeWithText("Tentar novamente").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, retries) }
        capture("error")
        val guidance = captureFailureGuidance(CaptureFailureCode.BrowserRequired)
        compose.runOnIdle { state.value = ShareCaptureState.Failed(guidance, presentation = metadata) }
        compose.onNodeWithText(guidance, useUnmergedTree = true).assertIsDisplayed()
        capture("browser-required")
        compose.runOnIdle { state.value = ShareCaptureState.Saving(
            CapturePresentation("Trecho de artigo selecionado", "Texto selecionado"), CaptureStage.Persisting) }
        compose.onNodeWithText("Texto selecionado", useUnmergedTree = true).assertIsDisplayed()
        capture("selected-text")
        compose.runOnIdle { state.value = ShareCaptureState.Failed(guidance, presentation = metadata) }
        compose.onNodeWithText("Fechar").performClick()
        compose.runOnIdle { assertEquals(1, closes) }
        compose.runOnIdle { state.value = ShareCaptureState.Failed("Conteúdo inválido.", canRetry = false) }
        compose.onNodeWithText("Tentar novamente").assertDoesNotExist()
    }

    @Test fun processTextIntentReadsOnlyExplicitSelection() {
        val selection = "  Selected passage https://example.com/reference  "
        val intent = Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain")
            .putExtra(Intent.EXTRA_PROCESS_TEXT, selection)
            .putExtra(Intent.EXTRA_TEXT, "https://example.com/not-selection")
            .putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
        assertEquals(selection, captureIntentText(intent))
        assertEquals(null, captureIntentText(Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "not a selection")))
        assertEquals(null, captureIntentText(Intent(Intent.ACTION_VIEW).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, selection)))
        assertEquals(selection, captureIntentText(Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, selection)))
    }

    @Test fun selectedTextUsesDurableCaptureNotLinkBatchAndKeepsOperationOnRetry() {
        val raw = "https://example.com/one\nhttps://example.com/two"
        val calls = mutableListOf<Triple<String, String, Boolean>>()
        val model = ShareCaptureViewModel(
            captureContent = { error("must not use direct capture") },
            queuedCapture = { text, id, retry, _ ->
                calls += Triple(text, id, retry)
                if (retry) CaptureOutcome.Saved("selection-id") else CaptureOutcome.Failed
            },
            operationId = "selection-operation",
            batchCapture = { _, _ -> error("selection is never a link batch") },
            selectedText = true,
        )
        model.start(raw, "Ignored subject")
        drainMain()
        assertTrue(model.state.value is ShareCaptureState.Failed)
        assertEquals("Texto selecionado", model.state.value.presentation.source)
        model.retry()
        drainMain()
        assertEquals(listOf(Triple(raw, "selection-operation", false),
            Triple(raw, "selection-operation", true)), calls)
        assertEquals("selection-id", (model.state.value as ShareCaptureState.Saved).articleId)
    }

    @Test fun selectedTextOversizeOrBlankNeverFallsBackToDirectCapture() {
        for (raw in listOf("   ", "é".repeat(300_000))) {
            val model = ShareCaptureViewModel(
                captureContent = { error("must not use direct capture") },
                queuedCapture = { _, _, _, _ -> error("must reject invalid selection") },
                selectedText = true,
            )
            model.start(raw, null)
            drainMain()
            assertTrue(!(model.state.value as ShareCaptureState.Failed).canRetry)
        }
    }


    @Test fun typedFailureShowsGuidanceAndRemainsRetryable() {
        val model = ShareCaptureViewModel(
            captureContent = { error("must use queue") },
            queuedCapture = { _, _, _, _ -> CaptureOutcome.Rejected(CaptureFailureCode.BrowserRequired) },
        )
        model.start("https://example.com/dynamic", null)
        drainMain()
        val state = model.state.value as ShareCaptureState.Failed
        assertEquals(captureFailureGuidance(CaptureFailureCode.BrowserRequired), state.message)
        assertTrue(state.canRetry)
    }

}
