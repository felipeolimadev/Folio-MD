package com.felipeserver.nous_readitlater

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat

internal const val READER_SPEECH_NOTIFICATION_TITLE = "Narração do Folio"

internal fun readerSpeechNotificationText(playing: Boolean): String =
    if (playing) "Leitura em voz alta" else "Pausado"

internal fun readerSpeechPlaybackState(
    active: Boolean,
    playing: Boolean,
    speed: Float = 1f,
    positionMs: Long = PlaybackState.PLAYBACK_POSITION_UNKNOWN,
    seekable: Boolean = false,
): PlaybackState {
    val transportActions = PlaybackState.ACTION_PLAY or
        PlaybackState.ACTION_PAUSE or
        PlaybackState.ACTION_STOP or
        PlaybackState.ACTION_SKIP_TO_PREVIOUS or
        PlaybackState.ACTION_SKIP_TO_NEXT
    val actions = transportActions or
        (if (active && seekable) PlaybackState.ACTION_SEEK_TO else 0L)
    val state = when {
        !active -> PlaybackState.STATE_STOPPED
        playing -> PlaybackState.STATE_PLAYING
        else -> PlaybackState.STATE_PAUSED
    }
    return PlaybackState.Builder()
        .setActions(actions)
        .setState(
            state,
            if (active && seekable) positionMs.coerceAtLeast(0L) else PlaybackState.PLAYBACK_POSITION_UNKNOWN,
            if (playing) speed.coerceIn(.5f, 2f) else 0f,
        )
        .build()
}

internal fun readerSpeechMetadata(state: ReaderSpeechState): MediaMetadata =
    MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_TITLE, READER_SPEECH_NOTIFICATION_TITLE)
        .putString(MediaMetadata.METADATA_KEY_ARTIST, "Folio")
        .putString(MediaMetadata.METADATA_KEY_ALBUM, "Leitura em voz alta")
        .putLong(MediaMetadata.METADATA_KEY_TRACK_NUMBER, (state.position + 1).toLong())
        .putLong(MediaMetadata.METADATA_KEY_NUM_TRACKS, state.total.toLong())
        .putLong(MediaMetadata.METADATA_KEY_DURATION, state.estimatedDurationMs)
        .putString(MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION, "Duração estimada")
        .build()

internal class ReaderSpeechPlaybackService : Service() {
    private val app: ReaderApplication get() = application as ReaderApplication
    private var mediaSession: MediaSession? = null
    private var foregroundStarted = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        mediaSession = MediaSession(this, SESSION_TAG).apply {
            setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS)
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    app.activeReaderSpeech?.play() ?: stopPlayback()
                }

                override fun onPause() {
                    app.activeReaderSpeech?.pause()
                }

                override fun onStop() {
                    stopPlayback()
                }

                override fun onSkipToNext() {
                    app.activeReaderSpeech?.skip(1)
                }

                override fun onSkipToPrevious() {
                    app.activeReaderSpeech?.skip(-1)
                }

                override fun onSeekTo(pos: Long) {
                    app.activeReaderSpeech?.seekToTime(pos) ?: stopPlayback()
                }
            })
            setSessionActivity(
                PendingIntent.getActivity(
                    this@ReaderSpeechPlaybackService,
                    SESSION_ACTIVITY_REQUEST,
                    Intent(this@ReaderSpeechPlaybackService, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> app.activeReaderSpeech?.let(::showForeground) ?: stopPlayback(startId)
            ACTION_UPDATE -> app.activeReaderSpeech?.let(::updateForeground) ?: stopPlayback(startId)
            ACTION_PLAY -> app.activeReaderSpeech?.play() ?: stopPlayback(startId)
            ACTION_PAUSE -> app.activeReaderSpeech?.pause() ?: stopPlayback(startId)
            ACTION_PREVIOUS -> app.activeReaderSpeech?.skip(-1) ?: stopPlayback(startId)
            ACTION_NEXT -> app.activeReaderSpeech?.skip(1) ?: stopPlayback(startId)
            ACTION_STOP -> stopPlayback(startId)
            ACTION_STOP_IF_IDLE -> app.activeReaderSpeech?.let(::showForeground) ?: stopPlayback(startId)
            else -> app.activeReaderSpeech?.let(::showForeground) ?: stopPlayback(startId)
        }
        return START_NOT_STICKY
    }

    private fun showForeground(state: ReaderSpeechState) {
        val notification = buildNotification(state)
        if (!foregroundStarted) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
            foregroundStarted = true
        } else {
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
        }
        updateMediaSession(state)
    }

    private fun updateForeground(state: ReaderSpeechState) {
        if (!foregroundStarted) showForeground(state)
        else {
            updateMediaSession(state)
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(state))
        }
    }

    private fun updateMediaSession(state: ReaderSpeechState) {
        val session = mediaSession ?: return
        session.setMetadata(readerSpeechMetadata(state))
        session.setPlaybackState(
            readerSpeechPlaybackState(
                active = true,
                playing = state.playing,
                speed = state.speed,
                positionMs = state.estimatedPositionMs,
                seekable = state.hasSeekableTimeline,
            ),
        )
        session.isActive = true
    }

    internal fun buildNotification(state: ReaderSpeechState): Notification {
        val playOrPause = if (state.playing) ACTION_PAUSE else ACTION_PLAY
        val playOrPauseIcon = if (state.playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val playOrPauseLabel = if (state.playing) "Pausar" else "Reproduzir"
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.nous_notification_icon)
            .setContentTitle(READER_SPEECH_NOTIFICATION_TITLE)
            .setContentText(readerSpeechNotificationText(state.playing))
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    SESSION_ACTIVITY_REQUEST,
                    Intent(this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .setDeleteIntent(servicePendingIntent(ACTION_STOP, DELETE_REQUEST))
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_previous,
                    "Trecho anterior",
                    servicePendingIntent(ACTION_PREVIOUS, PREVIOUS_REQUEST),
                ).build(),
            )
            .addAction(
                Notification.Action.Builder(
                    playOrPauseIcon,
                    playOrPauseLabel,
                    servicePendingIntent(playOrPause, PLAY_PAUSE_REQUEST),
                ).build(),
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_next,
                    "Próximo trecho",
                    servicePendingIntent(ACTION_NEXT, NEXT_REQUEST),
                ).build(),
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Parar",
                    servicePendingIntent(ACTION_STOP, STOP_REQUEST),
                ).build(),
            )
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(mediaSession?.sessionToken)
                    .setShowActionsInCompactView(0, 1),
            )
            .build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent =
        PendingIntent.getService(
            this,
            requestCode,
            Intent(this, ReaderSpeechPlaybackService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Narração do Folio",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Controles da narração em segundo plano"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun stopPlayback(startId: Int? = null) {
        app.activeReaderSpeech?.stopFromService()
        mediaSession?.apply {
            setPlaybackState(readerSpeechPlaybackState(active = false, playing = false))
            isActive = false
        }
        if (foregroundStarted) stopForeground(STOP_FOREGROUND_REMOVE)
        foregroundStarted = false
        if (startId == null) stopSelf() else stopSelf(startId)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        if (foregroundStarted) app.activeReaderSpeech?.stopFromService()
        mediaSession?.apply {
            setCallback(null)
            isActive = false
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        internal const val ACTION_START = "com.felipeserver.nous_readitlater.speech.START"
        internal const val ACTION_UPDATE = "com.felipeserver.nous_readitlater.speech.UPDATE"
        internal const val ACTION_PLAY = "com.felipeserver.nous_readitlater.speech.PLAY"
        internal const val ACTION_PAUSE = "com.felipeserver.nous_readitlater.speech.PAUSE"
        internal const val ACTION_PREVIOUS = "com.felipeserver.nous_readitlater.speech.PREVIOUS"
        internal const val ACTION_NEXT = "com.felipeserver.nous_readitlater.speech.NEXT"
        internal const val ACTION_STOP = "com.felipeserver.nous_readitlater.speech.STOP"
        internal const val ACTION_STOP_IF_IDLE = "com.felipeserver.nous_readitlater.speech.STOP_IF_IDLE"

        private const val CHANNEL_ID = "folio_reader_speech"
        private const val NOTIFICATION_ID = 7301
        private const val SESSION_TAG = "FolioReaderSpeech"
        private const val SESSION_ACTIVITY_REQUEST = 7302
        private const val PREVIOUS_REQUEST = 7303
        private const val PLAY_PAUSE_REQUEST = 7304
        private const val NEXT_REQUEST = 7305
        private const val STOP_REQUEST = 7306
        private const val DELETE_REQUEST = 7307

        internal fun start(context: android.content.Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, ReaderSpeechPlaybackService::class.java).setAction(ACTION_START),
            )
        }

        internal fun update(context: android.content.Context) {
            context.startService(
                Intent(context, ReaderSpeechPlaybackService::class.java).setAction(ACTION_UPDATE),
            )
        }

        internal fun stop(context: android.content.Context) {
            context.startService(
                Intent(context, ReaderSpeechPlaybackService::class.java).setAction(ACTION_STOP_IF_IDLE),
            )
        }
    }
}
