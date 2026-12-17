package com.felipeserver.nous_readitlater

import android.app.Notification
import android.media.session.PlaybackState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReaderSpeechMediaSessionTest {
    @Test
    fun playbackStateExposesOnlySupportedTransportActions() {
        val expectedActions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_STOP or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SKIP_TO_NEXT

        val playing = readerSpeechPlaybackState(active = true, playing = true, speed = 1.5f)
        val paused = readerSpeechPlaybackState(active = true, playing = false)
        val stopped = readerSpeechPlaybackState(active = false, playing = false)

        assertEquals(PlaybackState.STATE_PLAYING, playing.state)
        assertEquals(PlaybackState.STATE_PAUSED, paused.state)
        assertEquals(PlaybackState.STATE_STOPPED, stopped.state)
        assertEquals(expectedActions, playing.actions)
        assertEquals(PlaybackState.PLAYBACK_POSITION_UNKNOWN, playing.position)
        assertEquals(1.5f, playing.playbackSpeed, 0.001f)
        assertEquals(0f, paused.playbackSpeed, 0.001f)
    }

    @Test
    fun notificationIsPersistentAndDoesNotExposeArticleContent() {
        val app = RuntimeEnvironment.getApplication() as ReaderApplication
        val controller = Robolectric.buildService(ReaderSpeechPlaybackService::class.java).create()
        val service = controller.get()
        val notification = service.buildNotification(
            ReaderSpeechState(app, "private-article-id"),
        )

        assertEquals(
            READER_SPEECH_NOTIFICATION_TITLE,
            notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString(),
        )
        assertEquals(
            readerSpeechNotificationText(playing = false),
            notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString(),
        )
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertTrue(notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
        assertEquals(4, notification.actions.size)
        assertFalse(notification.extras.toString().contains("private-article-id"))

        controller.destroy()
    }

    @Test
    fun activeSpeechSessionSurvivesReaderCompositionDisposal() {
        val app = RuntimeEnvironment.getApplication() as ReaderApplication
        val state = ReaderSpeechState(app, "article-1")

        state.attach()
        app.activateReaderSpeech(state)
        state.detach()

        assertFalse(state.isDisposed)
        assertTrue(app.activeReaderSpeech === state)

        app.releaseReaderSpeech(state)
        state.close()

        assertTrue(state.isDisposed)
        assertEquals(null, app.activeReaderSpeech)
    }

    @Test
    fun notificationTextIsGenericForLockScreenPrivacy() {
        assertEquals("Leitura em voz alta", readerSpeechNotificationText(playing = true))
        assertEquals("Pausado", readerSpeechNotificationText(playing = false))
    }
}
