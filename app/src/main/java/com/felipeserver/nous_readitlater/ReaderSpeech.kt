package com.felipeserver.nous_readitlater

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.view.textclassifier.TextClassificationManager
import android.view.textclassifier.TextLanguage
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Locale

internal data class SpeechChunk(val item: Int, val text: String)

internal fun speechChunks(blocks: List<ReaderTextBlock>, maximum: Int = 1200): List<SpeechChunk> = buildList {
    require(maximum > 1)
    blocks.forEach { block ->
        var remaining = block.text.trim()
        while (remaining.isNotEmpty()) {
            var end = if (remaining.length <= maximum) remaining.length else
                remaining.lastIndexOf(' ', maximum).takeIf { it >= maximum / 2 } ?: maximum
            if (end < remaining.length && Character.isHighSurrogate(remaining[end - 1])) end--
            add(SpeechChunk(block.item, remaining.substring(0, end)))
            remaining = remaining.substring(end).trimStart()
        }
    }
}

internal class ReaderSpeechState(private val context: Context, internal val articleId: String?) {
    private val prefs = context.getSharedPreferences("folio_reader_speech", Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var audioFocusRequest: AudioFocusRequest? = null
    private var resumeAfterFocusGain = false
    private var engine: TextToSpeech? = null
    private var disposed = false
    private var uiAttachmentCount = 0
    private var preparedNavigation: ReaderNavigationContent? = null
    private var hasPreparedNavigation = false

    internal val isDisposed: Boolean get() = disposed

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        handler.post {
            when (change) {
                AudioManager.AUDIOFOCUS_GAIN -> {
                    if (resumeAfterFocusGain && !disposed) {
                        resumeAfterFocusGain = false
                        play()
                    }
                }
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                    if (playing) {
                        resumeAfterFocusGain = true
                        pauseForFocusLoss()
                    }
                }
                AudioManager.AUDIOFOCUS_LOSS -> {
                    resumeAfterFocusGain = false
                    if (playing) pauseForFocusLoss()
                    abandonAudioFocus()
                }
            }
        }
    }
    private var serial = 0L
    private var activeId: String? = null
    private var offset = 0
    private var baseOffset = 0
    private var chunks: List<SpeechChunk> = emptyList()
    private var timeline = ReaderSpeechTimeline.estimate(emptyList())
    private var sleepTask: Runnable? = null
    private var progressSessionUpdate: Runnable? = null
    private var lastProgressSessionUpdateAt = 0L
    private var preparedPosition = false
    var ready by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var detecting by mutableStateOf(false)
        private set
    var detectedLanguage by mutableStateOf<String?>(null)
        private set
    var language by mutableStateOf(prefs.getString("lang.$articleId", "").orEmpty())
        private set
    var voiceName by mutableStateOf(prefs.getString("voice.$articleId", "").orEmpty())
        private set
    var voices by mutableStateOf<List<Voice>>(emptyList())
        private set
    var speed by mutableFloatStateOf(prefs.getFloat("speed", 1f).coerceIn(.5f, 2f))
        private set
    var pitch by mutableFloatStateOf(prefs.getFloat("pitch", 1f).coerceIn(.7f, 1.3f))
        private set
    var position by mutableIntStateOf(0)
        private set
    internal val characterOffset: Int get() = offset
    internal val estimatedDurationMs: Long get() = timeline.durationMs
    internal val estimatedPositionMs: Long get() = timeline.positionMs(position, offset)
    internal val hasSeekableTimeline: Boolean get() = timeline.isSeekable
    var total by mutableIntStateOf(0)
        private set
    var currentItem by mutableIntStateOf(0)
        private set
    var follow by mutableStateOf(false)
    var sleepMinutes by mutableIntStateOf(0)
        private set
    var excerpt by mutableStateOf("")
        private set
    val effectiveLanguage: String? get() = language.ifBlank { detectedLanguage.orEmpty() }.takeIf(String::isNotBlank)
    val languages: List<String> get() = voices.map { it.locale.toLanguageTag() }.distinct().sortedBy { Locale.forLanguageTag(it).getDisplayName(Locale.getDefault()) }
    val matchingVoices: List<Voice> get() = effectiveLanguage?.let { tag ->
        voices.filter { it.locale.language == Locale.forLanguageTag(tag).language }
    }.orEmpty()

    fun initialize() {
        if (engine != null || disposed || articleId == null) return
        error = null
        val tts = TextToSpeech(context) { status ->
            handler.post {
                if (disposed) return@post
                ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    engine?.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build(),
                    )
                    voices = runCatching { engine?.voices.orEmpty().sortedWith(compareBy<Voice> { it.isNetworkConnectionRequired }.thenBy { it.locale.toLanguageTag() }.thenBy { it.name }) }.getOrDefault(emptyList())
                } else error = "Motor de voz indisponível. Verifique as configurações de síntese de voz do Android."
            }
        }
        engine = tts
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                handler.post {
                    if (!disposed && utteranceId == activeId && playing) {
                        offset = (baseOffset + start).coerceIn(0, chunks.getOrNull(position)?.text?.length ?: 0)
                        scheduleProgressSessionUpdate()
                    }
                }
            }
            override fun onDone(utteranceId: String?) {
                handler.post {
                    if (disposed || utteranceId != activeId || !playing) return@post
                    if (position + 1 < chunks.size) { updatePosition(position + 1); speakCurrent() }
                    else {
                        playing = false
                        activeId = null
                        offset = 0
                        updatePosition(0)
                        clearTimer()
                        abandonAudioFocus()
                        application?.releaseReaderSpeech(this@ReaderSpeechState)
                        if (uiAttachmentCount == 0) disposeEngine()
                    }
                }
            }
            @Deprecated("Android legacy callback")
            override fun onError(utteranceId: String?) {
                handler.post {
                    if (!disposed && utteranceId == activeId) {
                        playing = false; activeId = null
                        error = "Não foi possível narrar este trecho. Confira a voz ou o idioma instalado."
                        abandonAudioFocus()
                        notifySession()
                    }
                }
            }
        })
    }

    suspend fun prepare(navigation: ReaderNavigationContent?) {
        if (hasPreparedNavigation && preparedNavigation == navigation) return
        pause()
        preparedPosition = false
        detecting = navigation != null
        val (parts, detected) = withContext(Dispatchers.Default) {
            val blocks = navigation?.blocks.orEmpty()
            val parts = speechChunks(blocks)
            val sample = buildString {
                for (block in blocks) {
                    append(block.text.take((4000 - length).coerceAtLeast(0))).append(' ')
                    if (length >= 4000) break
                }
            }.take(4000)
            val detected = if (sample.isBlank()) null else runCatching {
                val manager = context.getSystemService(TextClassificationManager::class.java)
                val result = manager?.textClassifier?.detectLanguage(TextLanguage.Request.Builder(sample).build())
                val locale = result?.takeIf { it.localeHypothesisCount > 0 }?.getLocale(0)
                locale?.takeIf { (result?.getConfidenceScore(it) ?: 0f) >= .55f }?.toLanguageTag()
            }.getOrNull()
            parts to detected
        }
        if (disposed) return
        chunks = parts
        total = parts.size
        timeline = ReaderSpeechTimeline.estimate(parts, speed)
        detectedLanguage = detected
        preparedNavigation = navigation
        hasPreparedNavigation = true
        detecting = false
        updatePosition(0)
    }

    fun startNear(item: Int) {
        if (preparedPosition || total == 0) return
        preparedPosition = true
        updatePosition(chunks.indexOfFirst { it.item >= item }.takeIf { it >= 0 } ?: 0)
    }

    private fun updatePosition(index: Int, characterOffset: Int = 0) {
        position = index.coerceIn(0, (chunks.lastIndex).coerceAtLeast(0))
        offset = characterOffset.coerceIn(0, chunks.getOrNull(position)?.text?.length ?: 0)
        currentItem = chunks.getOrNull(position)?.item ?: 0
        excerpt = chunks.getOrNull(position)?.text.orEmpty()
        notifySession()
    }

    fun chooseLanguage(tag: String) {
        pause()
        language = tag; voiceName = ""; error = null
        prefs.edit().putString("lang.$articleId", tag).remove("voice.$articleId").apply()
    }

    fun chooseVoice(name: String) {
        pause(); voiceName = name; error = null
        prefs.edit().putString("voice.$articleId", name).apply()
    }

    fun changeSpeed(value: Float) {
        speed = value.takeIf { it.isFinite() }?.coerceIn(.5f, 2f) ?: 1f
        prefs.edit().putFloat("speed", speed).apply()
        engine?.setSpeechRate(speed)
        timeline = ReaderSpeechTimeline.estimate(chunks, speed)
        notifySession()
    }
    fun changePitch(value: Float) {
        pitch = value.coerceIn(.7f, 1.3f)
        prefs.edit().putFloat("pitch", pitch).apply()
        engine?.setPitch(pitch)
    }

    private fun configure(): Boolean {
        val tts = engine ?: return false
        val tag = effectiveLanguage
        if (tag == null) { error = "Não foi possível identificar o idioma. Selecione um idioma para ouvir."; return false }
        val locale = Locale.forLanguageTag(tag)
        val selected = matchingVoices.firstOrNull { it.name == voiceName }
            ?: matchingVoices.firstOrNull { !it.isNetworkConnectionRequired && it.locale == locale }
            ?: matchingVoices.firstOrNull { !it.isNetworkConnectionRequired }
            ?: matchingVoices.firstOrNull { it.locale == locale }
            ?: matchingVoices.firstOrNull()
        val result = if (selected != null) tts.setVoice(selected) else tts.setLanguage(locale)
        if (result < 0 || tts.voice?.locale?.language?.let { it != locale.language } == true) {
            error = "Não há voz disponível para ${locale.getDisplayName(Locale.getDefault())}. Instale uma voz no Android."
            return false
        }
        tts.setSpeechRate(speed)
        tts.setPitch(pitch)
        return true
    }

    fun play() {
        if (!ready || total == 0 || detecting || disposed) return
        if (offset >= (chunks.getOrNull(position)?.text?.length ?: 0)) {
            updatePosition(if (position >= chunks.lastIndex) 0 else position + 1)
        }
        error = null
        if (!configure()) return
        if (!requestAudioFocus()) {
            error = "Não foi possível obter foco de áudio para iniciar a narração."
            return
        }
        application?.activateReaderSpeech(this)
        preparedPosition = true
        playing = true
        speakCurrent()
        notifySession()
    }
    private fun speakCurrent() {
        val chunk = chunks.getOrNull(position) ?: return
        baseOffset = offset.coerceIn(0, (chunk.text.length - 1).coerceAtLeast(0))
        val id = "folio-${++serial}"
        activeId = id
        if (engine?.speak(chunk.text.substring(baseOffset), TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) {
            activeId = null
            playing = false
            error = "Falha ao iniciar a narração."
            abandonAudioFocus()
            notifySession()
            application?.releaseReaderSpeech(this)
            if (uiAttachmentCount == 0) disposeEngine()
        }
    }

    fun pause() = pauseInternal(abandonFocus = true, updateSession = true)

    private fun pauseForFocusLoss() = pauseInternal(abandonFocus = false, updateSession = true)

    private fun pauseInternal(abandonFocus: Boolean, updateSession: Boolean) {
        clearProgressSessionUpdate()
        activeId = null
        playing = false
        engine?.stop()
        if (abandonFocus) {
            resumeAfterFocusGain = false
            abandonAudioFocus()
        }
        if (updateSession) notifySession()
    }

    private fun requestAudioFocus(): Boolean {
        if (audioFocusRequest != null) return true
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener(audioFocusListener, handler)
            .setWillPauseWhenDucked(true)
            .setAcceptsDelayedFocusGain(false)
            .build()
        audioFocusRequest = request
        val granted = audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!granted) audioFocusRequest = null
        return granted
    }

    private fun abandonAudioFocus() {
        audioFocusRequest?.let(audioManager::abandonAudioFocusRequest)
        audioFocusRequest = null
    }

    private val application: ReaderApplication?
        get() = context.applicationContext as? ReaderApplication

    private fun notifySession() {
        clearProgressSessionUpdate()
        lastProgressSessionUpdateAt = SystemClock.uptimeMillis()
        application?.updateReaderSpeech(this)
    }

    private fun scheduleProgressSessionUpdate() {
        val now = SystemClock.uptimeMillis()
        val wait = 750L - (now - lastProgressSessionUpdateAt)
        if (wait <= 0L) {
            notifySession()
        } else if (progressSessionUpdate == null) {
            val task = Runnable {
                progressSessionUpdate = null
                if (!disposed && playing) notifySession()
            }
            progressSessionUpdate = task
            handler.postDelayed(task, wait)
        }
    }

    private fun clearProgressSessionUpdate() {
        progressSessionUpdate?.let(handler::removeCallbacks)
        progressSessionUpdate = null
    }

    fun toggle() { if (playing) pause() else play() }
    fun seek(index: Int) {
        if (total == 0 || index.coerceIn(0, total - 1) == position) return
        val resume = playing
        pause(); preparedPosition = true; updatePosition(index)
        if (resume) play()
    }

    fun seekToTime(positionMs: Long) {
        val target = timeline.locate(positionMs) ?: return
        if (target.chunkIndex == position && target.characterOffset == offset) return
        val atEnd = target.chunkIndex == chunks.lastIndex &&
            target.characterOffset >= (chunks.lastOrNull()?.text?.length ?: 0)
        val resume = playing && !atEnd
        pause()
        preparedPosition = true
        updatePosition(target.chunkIndex, target.characterOffset)
        if (resume) play()
    }

    fun skip(delta: Int) = seek(position + delta)
    fun sleep(minutes: Int) {
        clearTimer()
        if (minutes <= 0) return
        sleepMinutes = minutes
        sleepTask = Runnable { pause(); clearTimer() }.also { handler.postDelayed(it, minutes * 60_000L) }
    }
    private fun clearTimer() {
        sleepTask?.let(handler::removeCallbacks)
        sleepTask = null; sleepMinutes = 0
    }
    internal fun attach() {
        if (!disposed) uiAttachmentCount++
    }

    internal fun detach() {
        uiAttachmentCount = (uiAttachmentCount - 1).coerceAtLeast(0)
        if (uiAttachmentCount == 0 && application?.activeReaderSpeech !== this) close()
    }

    fun close() {
        if (application?.activeReaderSpeech === this || uiAttachmentCount > 0 || disposed) return
        disposeEngine()
    }

    private fun disposeEngine() {
        if (disposed) return
        disposed = true
        clearTimer()
        pauseInternal(abandonFocus = true, updateSession = false)
        engine?.shutdown()
        engine = null
    }

    internal fun stopFromService() {
        if (disposed) return
        clearTimer()
        pauseInternal(abandonFocus = true, updateSession = false)
        position = 0
        offset = 0
        currentItem = chunks.firstOrNull()?.item ?: 0
        excerpt = chunks.firstOrNull()?.text.orEmpty()
        application?.releaseReaderSpeech(this, stopService = false)
        if (uiAttachmentCount == 0) disposeEngine()
    }

    internal fun stopForReplacement() {
        disposeEngine()
    }
}

@Composable
internal fun rememberReaderSpeech(navigation: ReaderNavigationContent?, articleId: String?, enabled: Boolean, autoPlay: Boolean = false, request: Int = 0): ReaderSpeechState {
    val context = LocalContext.current.applicationContext
    val application = context as ReaderApplication
    val player = remember(context, articleId) {
        application.readerSpeechFor(articleId) ?: ReaderSpeechState(context, articleId)
    }
    DisposableEffect(player) {
        player.attach()
        onDispose { player.detach() }
    }
    LaunchedEffect(player, enabled, navigation, autoPlay, request) {
        if (enabled) {
            player.initialize()
            player.prepare(navigation)
            if (autoPlay) {
                snapshotFlow { player.ready || player.error != null }.first { it }
                if (player.ready && player.effectiveLanguage != null) player.play()
            }
        }
    }
    return player
}
