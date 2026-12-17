package com.felipeserver.nous_readitlater

import kotlin.math.roundToLong

internal data class SpeechTimelinePosition(
    val chunkIndex: Int,
    val characterOffset: Int,
    val positionMs: Long,
)

/**
 * A deterministic estimate for MediaSession scrubbing. Android TTS does not expose
 * a reliable duration, so the timeline is deliberately labelled/treated as estimated.
 */
internal class ReaderSpeechTimeline private constructor(
    private val chunks: List<SpeechChunk>,
    private val spans: List<Span>,
    val durationMs: Long,
) {
    private data class Span(val startMs: Long, val endMs: Long)

    val isSeekable: Boolean get() = chunks.isNotEmpty() && durationMs > 0L

    fun positionMs(chunkIndex: Int, characterOffset: Int): Long {
        if (!isSeekable) return 0L
        val index = chunkIndex.coerceIn(0, chunks.lastIndex)
        val chunk = chunks[index]
        val span = spans[index]
        val length = chunk.text.length
        if (length == 0) return span.startMs
        val offset = characterOffset.coerceIn(0, length)
        return span.startMs + ((span.endMs - span.startMs) * offset / length)
    }

    fun locate(positionMs: Long): SpeechTimelinePosition? {
        if (!isSeekable) return null
        val target = positionMs.coerceIn(0L, durationMs)
        if (target >= durationMs) {
            val index = chunks.lastIndex
            return SpeechTimelinePosition(index, chunks[index].text.length, durationMs)
        }

        // Lower-bound search: an exact chunk boundary belongs to the next chunk.
        var low = 0
        var high = spans.size
        while (low < high) {
            val middle = (low + high) ushr 1
            if (spans[middle].endMs <= target) low = middle + 1 else high = middle
        }
        val index = low.coerceIn(0, chunks.lastIndex)
        val span = spans[index]
        val duration = (span.endMs - span.startMs).coerceAtLeast(1L)
        val within = (target - span.startMs).coerceIn(0L, duration)
        val length = chunks[index].text.length
        val offset = ((within * length) / duration).toInt().coerceIn(0, length)
        return SpeechTimelinePosition(index, offset, target)
    }

    companion object {
        private const val MIN_CHUNK_DURATION_MS = 250L
        private const val MAX_CHUNK_DURATION_MS = 120_000L
        private const val MAX_TOTAL_DURATION_MS = Long.MAX_VALUE / 4
        private val whitespace = Regex("\\s+")

        fun estimate(chunks: List<SpeechChunk>, speed: Float = 1f): ReaderSpeechTimeline {
            val safeSpeed = speed.takeIf { it.isFinite() }?.coerceIn(.5f, 2f) ?: 1f
            var cursor = 0L
            val spans = chunks.map { chunk ->
                val duration = estimateChunkDuration(chunk.text, safeSpeed)
                val start = cursor
                cursor = (cursor + duration).coerceAtMost(MAX_TOTAL_DURATION_MS)
                Span(start, cursor)
            }
            return ReaderSpeechTimeline(chunks.toList(), spans, cursor)
        }

        private fun estimateChunkDuration(text: String, speed: Float): Long {
            if (text.isBlank()) return 0L
            val wordCount = text.trim().split(whitespace)
                .count { token -> token.any(Char::isLetterOrDigit) }.coerceAtLeast(1)
            val longPauses = text.count { it == '.' || it == '!' || it == '?' || it == '…' }
            val shortPauses = text.count { it == ',' || it == ';' || it == ':' }
            val base = wordCount * 360L + longPauses * 180L + shortPauses * 90L
            return (base / speed).roundToLong().coerceIn(MIN_CHUNK_DURATION_MS, MAX_CHUNK_DURATION_MS)
        }
    }
}
