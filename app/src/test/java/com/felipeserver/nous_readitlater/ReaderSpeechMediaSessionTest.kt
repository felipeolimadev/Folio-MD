package com.felipeserver.nous_readitlater

import android.app.Notification
import android.media.MediaMetadata
import android.media.session.PlaybackState
import kotlinx.coroutines.runBlocking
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
    fun playbackStateExposesEstimatedSeekOnlyWhenTimelineIsAvailable() {
        val seekable = readerSpeechPlaybackState(
            active = true, playing = false, positionMs = 1_250L, seekable = true,
        )
        val unavailable = readerSpeechPlaybackState(
            active = true, playing = false, seekable = false,
        )

        assertTrue((seekable.actions and PlaybackState.ACTION_SEEK_TO) != 0L)
        assertEquals(1_250L, seekable.position)
        assertFalse((unavailable.actions and PlaybackState.ACTION_SEEK_TO) != 0L)
        assertEquals(PlaybackState.PLAYBACK_POSITION_UNKNOWN, unavailable.position)
    }

    @Test
    fun seekToEstimatedPositionUpdatesChunkAndOffsetWithoutStartingPlayback() = runBlocking {
        val app = RuntimeEnvironment.getApplication() as ReaderApplication
        val state = ReaderSpeechState(app, "article-1")
        val navigation = ReaderNavigationContent(
            emptyList(),
            listOf(
                ReaderTextBlock(2, "First paragraph has several words."),
                ReaderTextBlock(5, "Second paragraph continues the narration."),
            ),
        )
        try {
            state.prepare(navigation)
            val timeline = ReaderSpeechTimeline.estimate(speechChunks(navigation.blocks))
            val target = timeline.locate(timeline.durationMs * 3 / 4)!!
            state.seekToTime(target.positionMs)

            assertEquals(target.chunkIndex, state.position)
            assertEquals(target.characterOffset, state.characterOffset)
            assertEquals(
                timeline.positionMs(target.chunkIndex, target.characterOffset),
                state.estimatedPositionMs,
            )
            assertFalse(state.playing)
        } finally {
            state.close()
        }
    }

    @Test
    fun mediaMetadataPublishesEstimatedDurationWithoutClaimingExactTiming() = runBlocking {
        val app = RuntimeEnvironment.getApplication() as ReaderApplication
        val state = ReaderSpeechState(app, "article-1")
        try {
            state.prepare(ReaderNavigationContent(
                emptyList(), listOf(ReaderTextBlock(1, "A short sentence for the estimated timeline.")),
            ))
            val metadata = readerSpeechMetadata(state)

            assertEquals(state.estimatedDurationMs, metadata.getLong(MediaMetadata.METADATA_KEY_DURATION))
            assertEquals("Duração estimada", metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION))
        } finally {
            state.close()
        }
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
