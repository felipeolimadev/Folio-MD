package com.felipeserver.nous_readitlater

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import com.felipeserver.nous_readitlater.data.ReaderAnnotationEntity

internal const val FOLIO_BLOCK_TAG = "folio-reader-block"

private data class Normalized(val text: String, val offsets: List<Int>)

// Match rendered characters, not Markdown syntax. Retain UTF-16 positions for
// Compose TextLayoutResult and normalize only whitespace.
private fun normalizeText(text: String): Normalized {
    val result = StringBuilder()
    val offsets = ArrayList<Int>()
    var whitespaceStart = -1
    text.forEachIndexed { index, char ->
        if (char.isWhitespace()) {
            if (result.isNotEmpty() && whitespaceStart < 0) whitespaceStart = index
        } else {
            if (whitespaceStart >= 0) { result.append(' '); offsets.add(whitespaceStart); whitespaceStart = -1 }
            result.append(char); offsets.add(index)
        }
    }
    return Normalized(result.toString(), offsets)
}

internal fun highlightTextRange(text: String, quote: String): IntRange? {
    val normalized = normalizeText(text)
    val needle = normalizeText(quote).text
    if (needle.isEmpty()) return null
    val start = normalized.text.indexOf(needle)
    if (start < 0 || normalized.text.indexOf(needle, start + 1) >= 0) return null
    return normalized.offsets[start]..normalized.offsets[start + needle.lastIndex]
}

/** Resolve a saved quote to text fragments by the original block hint. Older
 * records without a hint are matched only if there is one unambiguous anchor.
 * No approximate full-paragraph fallback and no notes painted as highlights.
 */
internal fun readerHighlightFragments(
    notes: List<ReaderAnnotationEntity>, navigation: ReaderNavigationContent?,
): Map<Int, List<String>> {
    val blocks = navigation?.blocks.orEmpty()
    val result = mutableMapOf<Int, MutableList<String>>()
    for (note in notes) {
        if (note.deleted || note.note.isNotBlank() || note.quote.isBlank()) continue
        val anchor = locateQuote(note.quote, note.block, navigation) ?: note.block ?: continue
        val index = blocks.indexOfFirst { it.item == anchor }
        if (index < 0) continue
        val first = blocks[index]
        val needle = normalizeText(note.quote).text
        val firstText = normalizeText(first.text).text
        if (needle.isEmpty()) continue
        if (firstText.contains(needle) || !note.quote.contains('\n')) {
            result.getOrPut(anchor) { mutableListOf() }.add(note.quote)
            continue
        }
        // Selections crossing nodes are split only after verifying contiguous
        // text from the start block. Newline differences are immaterial.
        val start = firstText.indexOf(normalizeText(note.quote.lineSequence().first()).text)
        if (start < 0) continue
        var remaining = needle
        val fragments = mutableListOf<Pair<Int, String>>()
        for (i in index until blocks.size) {
            val part = normalizeText(blocks[i].text).text.let { if (i == index) it.substring(start) else it }
            if (part.isEmpty()) continue
            if (part.startsWith(remaining)) {
                fragments.add(blocks[i].item to remaining)
                remaining = ""
                break
            }
            if (!remaining.startsWith(part + " ")) break
            fragments.add(blocks[i].item to part)
            remaining = remaining.substring(part.length + 1)
        }
        if (remaining.isEmpty()) fragments.forEach { (item, fragment) ->
            result.getOrPut(item) { mutableListOf() }.add(fragment)
        }
    }
    return result.mapValues { (_, fragments) -> fragments.distinct() }
}

/** Exact reselection, or an unambiguous subsection of a saved mark.
 * Never remove a note with a comment or a mark in a different block.
 */
internal fun matchingReaderHighlightIds(
    quote: String, block: Int?, notes: List<ReaderAnnotationEntity>, navigation: ReaderNavigationContent?,
): List<String> {
    val needle = normalizeText(quote).text
    val anchor = block ?: locateQuote(quote, null, navigation) ?: return emptyList()
    if (needle.isBlank()) return emptyList()
    val highlights = notes.filter { !it.deleted && it.note.isBlank() && it.quote.isNotBlank() }
    val exact = highlights.filter {
        normalizeText(it.quote).text == needle &&
            (locateQuote(it.quote, it.block, navigation) ?: it.block) == anchor
    }
    if (exact.isNotEmpty()) return exact.map { it.id }
    val candidates = highlights.filter { note ->
        readerHighlightFragments(listOf(note), navigation)[anchor].orEmpty().any { fragment ->
            highlightTextRange(fragment, quote) != null
        }
    }
    // If overlapping highlights are ambiguous, do not delete either implicitly.
    return candidates.singleOrNull()?.let { listOf(it.id) }.orEmpty()
}

internal data class ReaderBlockHighlight(val item: Int, val fragments: List<String>, val background: Color)
internal val LocalReaderBlockHighlight = staticCompositionLocalOf<ReaderBlockHighlight?> { null }

@Composable
internal fun FolioHighlightBlock(item: Int, fragments: List<String>, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalReaderBlockHighlight provides ReaderBlockHighlight(item, fragments, LocalReaderColorTokens.current.highlightBackground), content = content)
}
internal fun decorateReaderText(text: AnnotatedString, highlight: ReaderBlockHighlight?): AnnotatedString {
    if (highlight == null || text.isEmpty()) return text
    val builder = AnnotatedString.Builder(text)
    builder.addStringAnnotation(FOLIO_BLOCK_TAG, highlight.item.toString(), 0, text.length)
    highlight.fragments.mapNotNull { highlightTextRange(text.text, it) }.distinct().forEach {
        builder.addStyle(SpanStyle(background = highlight.background), it.first, it.last + 1)
    }
    return builder.toAnnotatedString()
}
