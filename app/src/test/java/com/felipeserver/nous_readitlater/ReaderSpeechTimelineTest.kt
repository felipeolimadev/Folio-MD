package com.felipeserver.nous_readitlater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderSpeechTimelineTest {
    private val chunks = listOf(
        SpeechChunk(2, "Alpha beta gamma delta."),
        SpeechChunk(7, "A second paragraph, with more words!"),
        SpeechChunk(9, "The final passage ends here."),
    )

    @Test
    fun estimatedDurationIsMonotonicAndSpeedAware() {
        val slow = ReaderSpeechTimeline.estimate(chunks, speed = .5f)
        val normal = ReaderSpeechTimeline.estimate(chunks, speed = 1f)
        val fast = ReaderSpeechTimeline.estimate(chunks, speed = 2f)

        assertTrue(slow.durationMs > normal.durationMs)
        assertTrue(normal.durationMs > fast.durationMs)
        assertTrue(normal.positionMs(0, 0) < normal.positionMs(1, 0))
        assertTrue(normal.positionMs(1, 0) < normal.positionMs(2, 0))
        assertEquals(normal.durationMs, normal.positionMs(2, chunks.last().text.length))
    }

    @Test
    fun seekMapsTimeToChunkAndCharacterOffset() {
        val timeline = ReaderSpeechTimeline.estimate(chunks)
        val firstChunkEnd = timeline.positionMs(0, chunks[0].text.length)
        val secondChunkMidpoint = timeline.positionMs(1, chunks[1].text.length / 2)

        val boundary = timeline.locate(firstChunkEnd)
        val middle = timeline.locate(secondChunkMidpoint)

        assertNotNull(boundary)
        assertEquals(1, boundary!!.chunkIndex)
        assertEquals(0, boundary.characterOffset)
        assertNotNull(middle)
        assertEquals(1, middle!!.chunkIndex)
        assertTrue(middle.characterOffset in 1 until chunks[1].text.length)
        assertEquals(secondChunkMidpoint, middle.positionMs)
    }

    @Test
    fun seekClampsBeforeStartAndAtEnd() {
        val timeline = ReaderSpeechTimeline.estimate(chunks)

        val before = timeline.locate(Long.MIN_VALUE)!!
        val after = timeline.locate(Long.MAX_VALUE)!!

        assertEquals(0, before.chunkIndex)
        assertEquals(0, before.characterOffset)
        assertEquals(0L, before.positionMs)
        assertEquals(chunks.lastIndex, after.chunkIndex)
        assertEquals(chunks.last().text.length, after.characterOffset)
        assertEquals(timeline.durationMs, after.positionMs)
    }

    @Test
    fun emptyTimelineIsNotSeekable() {
        val timeline = ReaderSpeechTimeline.estimate(emptyList())

        assertFalse(timeline.isSeekable)
        assertEquals(0L, timeline.durationMs)
        assertNull(timeline.locate(0L))
        assertEquals(0L, timeline.positionMs(0, 0))
    }
}
