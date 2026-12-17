package com.felipeserver.nous_readitlater

import android.content.Intent
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.felipeserver.nous_readitlater.data.SharedInputParser
import com.felipeserver.nous_readitlater.data.ArticleDatabase
import com.felipeserver.nous_readitlater.data.CaptureQueueEntry
import com.felipeserver.nous_readitlater.data.CaptureStage
import com.felipeserver.nous_readitlater.data.CaptureFailureCode
import com.felipeserver.nous_readitlater.data.CaptureBatch
import com.felipeserver.nous_readitlater.data.CaptureQueueScheduler
import com.nous.designsystem.ui.glass.*
import com.nous.designsystem.ui.theme.FrauncesDisplay
import java.io.File
import java.net.URI
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal const val CAPTURE_CONFIRMATION_MILLIS = 2000
private const val CAPTURE_FOREGROUND_WAIT_MILLIS = 3000L
internal const val SHARE_FOREGROUND_WAIT_MILLIS = 6000L
private const val CAPTURE_OPERATION_KEY = "folio.capture.operation"
private const val CAPTURE_WAVE_CLAIMED_KEY = "folio.capture.wave_claimed"
private const val MAX_SHARED_TEXT_CHARS = 1_000_000
internal const val EXTRA_CAPTURE_DESTINATION = "com.felipeserver.nous_readitlater.CAPTURE_DESTINATION"

internal enum class FolioCaptureEffectStyle(val label: String) {
    Reference("Reference"), Elegant("Elegant");

    companion object {
        fun parse(value: String?): FolioCaptureEffectStyle =
            entries.firstOrNull { it.name == value } ?: Reference
    }
}

internal const val CAPTURE_EFFECT_STYLE_KEY = "capture_effect_style"

/**
 * This opaque, short-lived feedback window does not render a glass backdrop.
 * Keep its animation renderer independent of the reader/library glass budget.
 * Explicit accessibility policies still suppress optical effects in NOUS.
 */
internal fun captureFeedbackPerformance(profile: GlassPerformanceProfile): GlassPerformanceProfile =
    when (profile) {
        GlassPerformanceProfile.Adaptive,
        GlassPerformanceProfile.Quality,
        GlassPerformanceProfile.Performance -> GlassPerformanceProfile.Quality
    }

internal fun captureConfirmationMillis(
    style: FolioCaptureEffectStyle, saved: Boolean, reduced: Boolean, durationScale: Float = 1f,
): Int {
    if (!saved || reduced) return CAPTURE_CONFIRMATION_MILLIS
    val wave = when (style) {
        FolioCaptureEffectStyle.Reference -> NousWaveStyle.ReferenceCenter
        FolioCaptureEffectStyle.Elegant -> NousWaveStyle.Elegant
    }
    // The optical sequence finishes the confirmation; no extra dwell.
    // The shared .51 component launches its wave only after morph settles.
    return (wave.durationMillis * durationScale.coerceIn(.3f, 3f)).toInt()
        .coerceAtLeast(1)
}

internal data class CapturePresentation(
    val title: String = "Link compartilhado",
    val source: String = "",
    val minutes: Int? = null,
    val thumbnail: File? = null,
)

internal sealed interface ShareCaptureState {
    val presentation: CapturePresentation
    data class Saving(override val presentation: CapturePresentation, val stage: CaptureStage? = null) : ShareCaptureState
    data class Queued(override val presentation: CapturePresentation, val batchCount: Int? = null) : ShareCaptureState
    data class Saved(val articleId: String, override val presentation: CapturePresentation) : ShareCaptureState
    data class Failed(val message: String, val canRetry: Boolean = true,
        override val presentation: CapturePresentation = CapturePresentation()) : ShareCaptureState
}

/**
 * Per retained capture ViewModel. Count only time in a resumed activity, with
 * a lease so a cancelled observer from a previous configuration cannot pause
 * a newer observer. Tap, dismiss and timeout still share one terminal gate.
 */
internal class ShareCaptureCompletion(waveAlreadyClaimed: Boolean = false) {
    internal data class VisibilityWindow(val generation: Long, val remainingMillis: Long)

    private var remaining: Long? = null
    private var visibleSince: Long? = null
    private var generation = 0L
    private var finished = false
    private var waveClaimed = waveAlreadyClaimed

    @Synchronized
    fun claimSuccessWave(): Boolean {
        if (finished || waveClaimed) return false
        waveClaimed = true
        return true
    }

    @Synchronized
    fun hasClaimedWave(): Boolean = waveClaimed

    @Synchronized
    fun beginVisible(now: Long, recommendedMillis: Int, minimumMillis: Int = CAPTURE_CONFIRMATION_MILLIS): VisibilityWindow {
        settleVisibleTime(now)
        val budget = remaining ?: recommendedMillis.coerceAtLeast(minimumMillis).toLong()
        remaining = budget
        visibleSince = now
        return VisibilityWindow(++generation, budget)
    }

    @Synchronized
    fun endVisible(window: VisibilityWindow, now: Long) {
        if (window.generation == generation) settleVisibleTime(now)
    }

    private fun settleVisibleTime(now: Long) {
        val start = visibleSince ?: return
        remaining = (checkNotNull(remaining) - (now - start).coerceAtLeast(0L)).coerceAtLeast(0L)
        visibleSince = null
    }

    @Synchronized
    fun tryFinish(window: VisibilityWindow? = null): Boolean {
        if (finished || (window != null && (window.generation != generation || visibleSince == null))) return false
        finished = true
        return true
    }
}

internal sealed interface CaptureOutcome {
    data class Saved(val articleId: String) : CaptureOutcome
    data object Queued : CaptureOutcome
    data object Failed : CaptureOutcome
    data class Rejected(val code: CaptureFailureCode) : CaptureOutcome
    data object Cancelled : CaptureOutcome
}

internal fun captureFailureGuidance(code: CaptureFailureCode): String = when (code) {
    CaptureFailureCode.EmptyBody -> "Sem conteúdo legível. Abra o site original."
    CaptureFailureCode.BrowserRequired -> "Abra a página no navegador. Selecione o texto e use Salvar no Folio."
    CaptureFailureCode.AccessRequired -> "Acesso restrito. Abra o site original no navegador."
}

/** Called only after enqueue has committed. A timeout acknowledges the durable
 * request, never the article. The worker continues independently of the card. */
internal suspend fun awaitCaptureOutcome(
    entries: Flow<CaptureQueueEntry?>,
    waitMillis: Long = CAPTURE_FOREGROUND_WAIT_MILLIS,
    onStage: (CaptureStage) -> Unit = {},
): CaptureOutcome {
    val terminal = withTimeoutOrNull(waitMillis) {
        // Wrap even a missing row so only an actual timeout returns null.
        listOf(entries.first { entry ->
            val stage = CaptureStage.fromStatus(entry?.status)
            if (stage != null) onStage(stage)
            stage == null
        })
    } ?: return CaptureOutcome.Queued
    val entry = terminal.single()
    return when (entry?.status) {
        "saved" -> entry.articleId?.let { CaptureOutcome.Saved(it) } ?: CaptureOutcome.Failed
        "failed" -> CaptureFailureCode.fromStored(entry.failureCode)?.let { CaptureOutcome.Rejected(it) } ?: CaptureOutcome.Failed
        "cancelled" -> CaptureOutcome.Cancelled
        else -> CaptureOutcome.Failed
    }
}

/** Shared entry point for both Android sharing and manual URL entry. */
internal suspend fun submitDurableCapture(
    context: Context, raw: String, id: String, retry: Boolean,
    onStage: (CaptureStage) -> Unit = {},
    waitMillis: Long = CAPTURE_FOREGROUND_WAIT_MILLIS,
    selectedText: Boolean = false,
): CaptureOutcome {
    val app = context.applicationContext
    val scheduler = CaptureQueueScheduler(app)
    scheduler.enqueue(raw, id, selectedText)
    if (retry) scheduler.retry(id)
    return awaitCaptureOutcome(ArticleDatabase.get(app).captureQueueDao().observe(id), waitMillis = waitMillis, onStage = onStage)
}

/** Recognize explicit URL-only lists, not prose containing incidental links.
 * Invalid/oversized URL lists are rejected instead of silently saving one URL.
 */
internal fun isSharedUrlBatch(raw: String): Boolean {
    val lines = raw.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
    return lines.size > 1 && lines.all {
        it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
    }
}

internal class ShareCaptureViewModel(
    private val captureContent: suspend (String) -> String,
    private val queuedCapture: (suspend (String, String, Boolean, (CaptureStage) -> Unit) -> CaptureOutcome)? = null,
    private val operationId: String = UUID.randomUUID().toString(),
    private val batchCapture: (suspend (String, String) -> Int)? = null,
    waveAlreadyClaimed: Boolean = false,
    private val selectedText: Boolean = false,
) : ViewModel() {
    val completion = ShareCaptureCompletion(waveAlreadyClaimed)
    private val _state = MutableStateFlow<ShareCaptureState>(ShareCaptureState.Saving(CapturePresentation()))
    val state = _state.asStateFlow()
    private var sharedText: String? = null
    private var initialPresentation = CapturePresentation()
    private var started = false
    private var batchCount: Int? = null

    fun start(raw: String?, subject: String?) {
        if (started) return
        started = true
        val text = raw?.takeIf { it.length <= MAX_SHARED_TEXT_CHARS }
        if (selectedText) {
            if (text.isNullOrBlank() || text.length > 512 * 1024 ||
                text.toByteArray(Charsets.UTF_8).size > 512 * 1024 || queuedCapture == null) {
                _state.value = ShareCaptureState.Failed(
                    "Não foi possível salvar o texto selecionado. Selecione até 512 KiB.",
                    canRetry = false,
                )
                return
            }
            initialPresentation = CapturePresentation(
                title = text.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(120)
                    ?: "Texto selecionado",
                source = "Texto selecionado",
            )
            sharedText = text
            save(text)
            return
        }
        val parsed = SharedInputParser.parse(text)
        if (parsed == null || text == null) {
            _state.value = ShareCaptureState.Failed("Não foi possível ler o conteúdo compartilhado.", canRetry = false)
            return
        }
        if (isSharedUrlBatch(text)) {
            val urls = try { CaptureBatch.urls(text) }
            catch (failure: IllegalArgumentException) {
                _state.value = ShareCaptureState.Failed(
                    failure.message ?: "Lista de links inválida.", canRetry = false,
                    presentation = CapturePresentation("Lista de links", "Compartilhamento"),
                )
                return
            }
            if (batchCapture == null) {
                _state.value = ShareCaptureState.Failed("Captura em lote indisponível.", canRetry = false)
                return
            }
            batchCount = urls.size
            initialPresentation = CapturePresentation(
                title = if (urls.size == 1) "1 link compartilhado" else "${urls.size} links compartilhados",
                source = "Lista de links",
            )
            sharedText = text
            save(text)
            return
        }
        val host = parsed.url?.let { runCatching { URI(it).host?.removePrefix("www.") }.getOrNull() }
        initialPresentation = CapturePresentation(
            title = subject?.trim()?.take(160)?.takeIf { it.isNotBlank() }
                ?: if (host != null) "Link compartilhado" else parsed.value.lineSequence().firstOrNull { it.isNotBlank() }?.take(120) ?: "Texto compartilhado",
            source = host ?: "Texto compartilhado",
        )
        sharedText = text
        save(text)
    }

    fun retry() {
        if ((_state.value as? ShareCaptureState.Failed)?.canRetry == true) sharedText?.let { save(it, retry = true) }
    }

    private fun save(text: String, retry: Boolean = false) {
        _state.value = ShareCaptureState.Saving(initialPresentation)
        viewModelScope.launch {
            val outcome = try {
                if (batchCount != null) {
                    val registered = checkNotNull(batchCapture).invoke(text, operationId)
                    check(registered == batchCount) { "O lote não foi registrado integralmente." }
                    sharedText = null
                    _state.value = ShareCaptureState.Queued(initialPresentation, registered)
                    return@launch
                }
                // Preserve the existing large-text capture path; never truncate.
                if (queuedCapture != null && text.toByteArray(Charsets.UTF_8).size <= 512 * 1024) {
                    queuedCapture.invoke(text, operationId, retry) { stage ->
                        _state.value = ShareCaptureState.Saving(initialPresentation, stage)
                    }
                } else {
                    check(!selectedText) { "Selected text requires a durable capture" }
                    CaptureOutcome.Saved(captureContent(text))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = ShareCaptureState.Failed(
                    CaptureFailureCode.fromFailure(failure)?.let(::captureFailureGuidance)
                        ?: if (selectedText) "Não foi possível salvar o texto. Tente novamente."
                    else "Confira sua conexão e tente novamente.",
                    presentation = initialPresentation,
                )
                return@launch
            }
            _state.value = when (outcome) {
                is CaptureOutcome.Saved -> {
                    sharedText = null
                    ShareCaptureState.Saved(outcome.articleId, initialPresentation)
                }
                CaptureOutcome.Queued -> {
                    sharedText = null
                    ShareCaptureState.Queued(initialPresentation)
                }
                is CaptureOutcome.Rejected -> ShareCaptureState.Failed(
                    captureFailureGuidance(outcome.code), presentation = initialPresentation,
                )
                CaptureOutcome.Failed -> ShareCaptureState.Failed(
                    "Não foi possível concluir o salvamento. Tente novamente.",
                    presentation = initialPresentation,
                )
                CaptureOutcome.Cancelled -> {
                    sharedText = null
                    ShareCaptureState.Failed("Salvamento cancelado.", canRetry = false, presentation = initialPresentation)
                }
            }
        }
    }
}

class ShareOverlayActivity : ComponentActivity() {
    private lateinit var captureModel: ShareCaptureViewModel
    private lateinit var operationId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        operationId = savedInstanceState?.getString(CAPTURE_OPERATION_KEY) ?: UUID.randomUUID().toString()
        val app = application as ReaderApplication
        val selectedText = intent.action == Intent.ACTION_PROCESS_TEXT
        captureModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ShareCaptureViewModel(
                    captureContent = app.articleRepository::captureSharedContent,
                    queuedCapture = { raw, id, retry, onStage ->
                        submitDurableCapture(app, raw, id, retry, onStage, waitMillis = SHARE_FOREGROUND_WAIT_MILLIS, selectedText = selectedText)
                    },
                    operationId = operationId,
                    batchCapture = { raw, id -> CaptureQueueScheduler(app).enqueueBatch(raw, id) },
                    waveAlreadyClaimed = savedInstanceState?.getBoolean(CAPTURE_WAVE_CLAIMED_KEY) ?: false,
                    selectedText = selectedText,
                ) as T
        })[ShareCaptureViewModel::class.java]
        captureModel.start(readSharedText(intent), intent.getStringExtra(Intent.EXTRA_SUBJECT))
        setContent {
            val prefs = getSharedPreferences("nous_preferences", MODE_PRIVATE)
            val dark = when (prefs.getString("theme", "system")) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            val reduceTransparency = prefs.getBoolean("glass_reduce_transparency", false)
            val effectStyle = remember { FolioCaptureEffectStyle.parse(prefs.getString(CAPTURE_EFFECT_STYLE_KEY, null)) }
            val reduceMotion = remember { Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            val requestedPerformance = remember { readFolioPerformance(this@ShareOverlayActivity) }
            val feedbackPerformance = captureFeedbackPerformance(requestedPerformance)
            FolioTheme(darkTheme = dark, reduceTransparency = reduceTransparency, reduceMotion = reduceMotion,
                glass = FolioGlassStyle.copy(contour = readFolioContour(this@ShareOverlayActivity)),
                performance = feedbackPerformance,
                performanceWindow = null) {
                val state by captureModel.state.collectAsState()
                // Deliberately exclude article titles, URLs, identifiers and payloads.
                ObserveGlassQuality { level ->
                    android.util.Log.i("FolioCaptureMotion",
                        "style=${effectStyle.name} glass=${requestedPerformance.name} feedback=${feedbackPerformance.name} tier=${level.name}")
                }
                val stateLabel = when (state) {
                    is ShareCaptureState.Saving -> "processing"
                    is ShareCaptureState.Saved -> "saved"
                    is ShareCaptureState.Queued -> "queued"
                    is ShareCaptureState.Failed -> "failed"
                }
                LaunchedEffect(stateLabel) {
                    android.util.Log.i("FolioCaptureMotion",
                        "state=$stateLabel reducedMotion=$reduceMotion reducedTransparency=$reduceTransparency")
                }
                val saved = state is ShareCaptureState.Saved
                val confirmation = saved || state is ShareCaptureState.Queued
                // Keep this decision stable through recompositions; a restored success
                // gets the same success slot but no repeated optical event.
                val playWave = remember(saved) { saved && !captureModel.completion.hasClaimedWave() }
                var morphSettled by remember(confirmation, saved) { mutableStateOf(false) }
                ShareOverlayContent(
                    state, captureModel::retry, ::closeCapture,
                    onOpen = ::openFolio,
                    waveEventId = UUID.fromString(operationId).mostSignificantBits,
                    effectStyle = effectStyle,
                    playSuccessWave = playWave,
                    onMorphComplete = {
                        if (saved && playWave) captureModel.completion.claimSuccessWave()
                        android.util.Log.i("FolioCaptureMotion",
                            "morphSettled=$stateLabel waveRequested=${saved && playWave && !reduceMotion && !reduceTransparency}")
                        morphSettled = true
                    },
                )
                // Start the retained accessibility budget only when the confirmation
                // surface is settled. The shared component has no internal timer.
                LaunchedEffect(confirmation, saved, morphSettled) {
                    if (confirmation && morphSettled) {
                        val accessibility = getSystemService(AccessibilityManager::class.java)
                        val baseTimeout = captureConfirmationMillis(effectStyle, saved,
                            reduceMotion || reduceTransparency || (saved && !playWave), MotionSettings.duration)
                        val timeout = accessibility?.getRecommendedTimeoutMillis(
                            baseTimeout,
                            AccessibilityManager.FLAG_CONTENT_TEXT or AccessibilityManager.FLAG_CONTENT_CONTROLS,
                        ) ?: baseTimeout
                        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                            // Align the first visible budget with the frame that starts
                            // the shared wave. No fixed post-animation delay.
                            if (saved && playWave && !reduceMotion && !reduceTransparency) withFrameNanos { }
                            val window = captureModel.completion.beginVisible(
                                SystemClock.elapsedRealtime(), timeout, minimumMillis = baseTimeout)
                            try {
                                delay(window.remainingMillis)
                                if (!isFinishing && !isDestroyed &&
                                    lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
                                    captureModel.completion.tryFinish(window)) finish()
                            } finally {
                                captureModel.completion.endVisible(window, SystemClock.elapsedRealtime())
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(CAPTURE_OPERATION_KEY, operationId)
        outState.putBoolean(CAPTURE_WAVE_CLAIMED_KEY, captureModel.completion.hasClaimedWave())
        super.onSaveInstanceState(outState)
    }

    private fun closeCapture() {
        if (!isFinishing && captureModel.completion.tryFinish()) finish()
    }

    private fun openFolio(articleId: String) {
        if (isFinishing || !captureModel.completion.tryFinish()) return
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_CAPTURE_DESTINATION, articleId)
        })
        finish()
    }

    private fun readSharedText(source: Intent): String? = captureIntentText(source)
}

/** PROCESS_TEXT is a save-only action: never return replacement text to the caller. */
internal fun captureIntentText(source: Intent): String? {
    if (source.type != "text/plain") return null
    return when (source.action) {
        Intent.ACTION_PROCESS_TEXT -> source.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
        Intent.ACTION_SEND -> source.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            ?: source.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
        else -> null
    }
}

/** Other apps' pixels are outside our window's Compose backdrop. Use the Folio
 * material surface instead of a fake live refraction of the originating app. */
@Composable
internal fun ShareOverlayContent(
    state: ShareCaptureState,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    onOpen: (String) -> Unit,
    waveEventId: Long? = null,
    effectStyle: FolioCaptureEffectStyle = FolioCaptureEffectStyle.Reference,
    playSuccessWave: Boolean = true,
    onMorphComplete: () -> Unit = {},
) {
    ProvideNousMorphMotion(
        if (LocalReduceMotion.current) NousMorphMotion.Reduced else LocalNousMorphMotion.current,
    ) {
        val presentationState = when (state) {
            is ShareCaptureState.Saving -> NousTransientFeedbackState.Processing
            is ShareCaptureState.Saved -> if (playSuccessWave) NousTransientFeedbackState.Success else NousTransientFeedbackState.Queued
            is ShareCaptureState.Queued -> NousTransientFeedbackState.Queued
            is ShareCaptureState.Failed -> NousTransientFeedbackState.Error
        }
        // Slots remain bound to their own domain state while outgoing content fades.
        // Never replace the outgoing saving content with the success label.
        var previousSaving by remember { mutableStateOf<ShareCaptureState.Saving?>(null) }
        var previousError by remember { mutableStateOf<ShareCaptureState.Failed?>(null) }
        var previousSaved by remember { mutableStateOf<ShareCaptureState.Saved?>(null) }
        var previousQueued by remember { mutableStateOf<ShareCaptureState.Queued?>(null) }
        SideEffect {
            when (state) {
                is ShareCaptureState.Saving -> previousSaving = state
                is ShareCaptureState.Failed -> previousError = state
                is ShareCaptureState.Saved -> previousSaved = state
                is ShareCaptureState.Queued -> previousQueued = state
            }
        }
        val reference = effectStyle == FolioCaptureEffectStyle.Reference
        val waiting = state is ShareCaptureState.Saving && state.stage == CaptureStage.Waiting
        val beam = (if (reference) NousBeamStyle.ReferenceLarge else NousBeamStyle.Elegant)
            .let { if (waiting) it.copy(intensity = 0f) else it }
        BoxWithConstraints(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 16.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val availableHeight = maxHeight
            val cardWidth = minOf(maxWidth, 420.dp)
            val capsuleWidth = minOf(maxWidth, 292.dp)
            NousTransientFeedback(
                operationId = waveEventId ?: 0L,
                state = presentationState,
                onDismiss = {},
                dismissalMode = NousFeedbackDismissalMode.External,
                modifier = Modifier.testTag("share-capture-card").then(
                    if (state is ShareCaptureState.Saved) Modifier.clickable(
                        role = Role.Button, onClickLabel = "Abrir artigo salvo",
                    ) { onOpen(state.articleId) } else Modifier
                ),
                surfaceColor = FolioPalette.Surface,
                accentColor = if (reference) Color(0xFF35BA00) else FolioPalette.Olive,
                beamStyle = beam,
                waveStyle = if (reference) NousWaveStyle.ReferenceCenter else NousWaveStyle.Elegant,
                cardCornerRadius = 26.dp,
                capsuleCornerRadius = 32.dp,
                morphAlignment = Alignment.BottomCenter,
                morphMillis = 320,
                onMorphComplete = { _, _ -> onMorphComplete() },
                processingContent = {
                    val value = state as? ShareCaptureState.Saving ?: previousSaving
                    if (value != null) ShareCaptureSlot(value, cardWidth, availableHeight, onRetry, onClose)
                },
                errorContent = {
                    val value = state as? ShareCaptureState.Failed ?: previousError
                    if (value != null) ShareCaptureSlot(value, cardWidth, availableHeight, onRetry, onClose)
                },
                successContent = {
                    val value = state as? ShareCaptureState.Saved ?: previousSaved
                    if (value != null) ShareCaptureSlot(value, capsuleWidth, availableHeight, onRetry, onClose)
                },
                queuedContent = {
                    // A restored success uses the neutral morph state solely to suppress
                    // wave replay. Its content and action remain actual committed success.
                    val value = if (state is ShareCaptureState.Saved && !playSuccessWave) state
                        else state as? ShareCaptureState.Queued ?: previousQueued
                    if (value != null) ShareCaptureSlot(value, capsuleWidth, availableHeight, onRetry, onClose)
                },
            )
        }
    }
}

@Composable
private fun ShareCaptureSlot(
    state: ShareCaptureState,
    width: androidx.compose.ui.unit.Dp,
    availableHeight: androidx.compose.ui.unit.Dp,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    val capsule = state is ShareCaptureState.Saved || state is ShareCaptureState.Queued
    Column(Modifier.width(width).heightIn(max = availableHeight).verticalScroll(rememberScrollState())
        .padding(if (capsule) 14.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(if (capsule) 0.dp else 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().then(if (state !is ShareCaptureState.Saved)
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            else Modifier)) {
            Box(Modifier.size(42.dp).clip(CircleShape)
                .background(if (state is ShareCaptureState.Failed) FolioPalette.Clay.copy(alpha = .15f) else FolioPalette.OliveSoft),
                contentAlignment = Alignment.Center) {
                when (state) {
                    is ShareCaptureState.Saving -> GlassLoader(size = 24.dp, color = FolioPalette.Olive, label = "Salvando")
                    is ShareCaptureState.Saved -> Icon(Icons.Outlined.Check, null, tint = FolioPalette.Olive)
                    is ShareCaptureState.Queued -> Icon(Icons.Outlined.Schedule, null, tint = FolioPalette.Secondary)
                    is ShareCaptureState.Failed -> Icon(Icons.Outlined.Info, null, tint = FolioPalette.Clay)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(when (state) {
                    is ShareCaptureState.Saving -> "Salvando no Folio"
                    is ShareCaptureState.Saved -> "Artigo salvo"
                    is ShareCaptureState.Queued -> state.batchCount?.let {
                        if (it == 1) "1 link registrado" else "$it links registrados"
                    } ?: "Na fila de salvamento"
                    is ShareCaptureState.Failed -> "Não foi possível salvar"
                }, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesDisplay),
                    color = FolioPalette.Ink)
                Text(when (state) {
                    is ShareCaptureState.Saving -> state.stage?.label ?: "Capturando e preparando a leitura"
                    is ShareCaptureState.Saved -> "Toque para abrir"
                    is ShareCaptureState.Queued -> if (state.batchCount != null) "Acompanhe em Ajustes"
                        else "Processamento em segundo plano"
                    is ShareCaptureState.Failed -> state.message
                }, style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
            }
        }
        if (!capsule) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FolioPalette.Muted).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(FolioPalette.OliveSoft),
                    contentAlignment = Alignment.Center) {
                    val thumbnail = state.presentation.thumbnail
                    if (thumbnail != null) AsyncImage(model = thumbnail, contentDescription = null,
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else Icon(if (state.presentation.source in setOf("Texto compartilhado", "Texto selecionado")) Icons.Outlined.Description else Icons.Outlined.Link,
                        null, tint = FolioPalette.Olive)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(state.presentation.title, fontFamily = FrauncesDisplay, style = MaterialTheme.typography.titleMedium,
                        color = FolioPalette.Ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    val subtitle = listOfNotNull(state.presentation.source.takeIf { it.isNotBlank() },
                        state.presentation.minutes?.let { "$it min de leitura" }).joinToString(" · ")
                    if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = FolioPalette.Secondary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            when (state) {
                is ShareCaptureState.Saving -> Unit // Real stage label already communicates progress.
                is ShareCaptureState.Saved, is ShareCaptureState.Queued -> Unit // Confirmations are compact.
                is ShareCaptureState.Failed -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    GlassTextAction("Fechar", onClose, accent = FolioPalette.Secondary)
                    if (state.canRetry) FolioPrimaryAction(onClick = onRetry, modifier = Modifier.weight(1f)) { Text("Tentar novamente") }
                }
            }
        }
    }
}

@Preview(name = "Captura — salvo", widthDp = 393, heightDp = 700)
@Composable
private fun ShareOverlayPreview() {
    FolioTheme(darkTheme = false, reduceMotion = true, reduceTransparency = true) {
        Box(Modifier.fillMaxSize().background(FolioPalette.Canvas)) {
            ShareOverlayContent(ShareCaptureState.Saved("sample", CapturePresentation("The future of intelligence", "example.com", 8)),
                onRetry = {}, onClose = {}, onOpen = {})
        }
    }
}
