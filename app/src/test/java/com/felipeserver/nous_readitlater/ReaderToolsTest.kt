package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.markdown.State
import com.felipeserver.nous_readitlater.markdown.parseMarkdown
import com.felipeserver.nous_readitlater.data.ReaderAnnotationEntity
import com.felipeserver.nous_readitlater.data.decodeAnnotation
import com.felipeserver.nous_readitlater.data.syncValue
import org.junit.Assert.*
import org.junit.Test

class ReaderToolsTest {
    @Test fun headingsAndSearchPointToActualLazyItems() {
        val source = "# Intro\n\nNeuralink neuralink [site](https://example.com/private-link).\n\n## Details\n\n~~~\n# not a heading\n~~~\n\nFinal section\n-------------\n\nEnd"
        val parsed = parseMarkdown(source) as State.Success
        val index = readerNavigationContent(parsed)
        assertEquals(listOf("Intro", "Details", "Final section"), index.headings.map { it.title })
        assertEquals(listOf(1, 2, 2), index.headings.map { it.level })
        for (heading in index.headings) assertTrue(heading.item in 1..parsed.node.children.size)
        val hits = index.search("NEURALINK")
        assertEquals(2, hits.size)
        assertEquals(hits.first().item, hits.last().item)
        assertTrue(hits.all { it.text.substring(it.start, it.end).equals("neuralink", true) })
        assertTrue(index.search("private-link").isEmpty())
        assertEquals(hits.first().item, locateQuote("Neuralink neuralink", null, index))
    }

    @Test fun editorialParagraphHeadingsSkipLinkedContentsAndRetainBodyAnchors() {
        val source = """
            **Contents**

            **[Part 1: The Human Colossus](#part1)**

            **[Part 2: The Brain](https://example.com/article#part2)**

            [A named section](#named)

            ---

            **Part 1: The Human Colossus**

            An ordinary paragraph with words.

            **Part 2: The Brain**

            **Part 2A: A detail**

            **A named section**

            **Important but not a section.**

            ~~~
            Part 9: A fake heading
            ~~~
        """.trimIndent()
        val parsed = parseMarkdown(source) as State.Success
        val headings = readerNavigationContent(parsed).headings
        assertEquals(listOf("Part 1: The Human Colossus", "Part 2: The Brain", "Part 2A: A detail", "A named section"), headings.map { it.title })
        assertEquals(listOf(1, 1, 2, 1), headings.map { it.level })
        for (heading in headings) {
            val node = parsed.node.children[heading.item - 1]
            assertFalse(source.substring(node.startOffset, node.endOffset).contains("](#"))
            assertTrue(node.startOffset > source.indexOf("---"))
        }
    }

    @Test fun numberedSectionsWithStrippedLinksPreferLaterBodyOccurrence() {
        val source = "Part 1: Intro\n\nPart 2: Details\n\nOpening paragraph.\n\nPart 1: Intro\n\nBody.\n\nPart 2: Details"
        val parsed = parseMarkdown(source) as State.Success
        val headings = readerNavigationContent(parsed).headings
        assertEquals(2, headings.size)
        assertTrue(parsed.node.children[headings.first().item - 1].startOffset > source.indexOf("Opening paragraph"))
    }

    @Test fun quoteAcrossBlocksResolvesOnlyVerifiedContiguousText() {
        val navigation = ReaderNavigationContent(emptyList(), listOf(
            ReaderTextBlock(1, "First sentence."), ReaderTextBlock(3, "Second sentence."),
            ReaderTextBlock(5, "Third sentence."),
        ))
        assertEquals(1, locateQuote("First sentence.\nSecond sentence.", null, navigation))
        assertNull(locateQuote("First sentence.\nThird sentence.", null, navigation))
    }

    @Test fun repeatedQuotesAcrossBlocksRemainUnresolvedDespiteLegacyBlockHint() {
        val navigation = ReaderNavigationContent(emptyList(), listOf(
            ReaderTextBlock(2, "Repeated sentence."), ReaderTextBlock(5, "Repeated sentence."),
        ))
        assertNull(locateQuote("Repeated sentence.", 2, navigation))
    }

    @Test fun uniqueQuoteCanResolveAfterItsLegacyBlockIndexMoves() {
        val navigation = ReaderNavigationContent(emptyList(), listOf(
            ReaderTextBlock(1, "Introductory text."), ReaderTextBlock(4, "Unique source sentence."),
        ))
        assertEquals(4, locateQuote("Unique source sentence.", 1, navigation))
    }

    @Test fun multiBlockQuoteSearchesLaterOccurrencesWithinTheSameBlock() {
        val navigation = ReaderNavigationContent(emptyList(), listOf(
            ReaderTextBlock(3, "First sentence. An unrelated sentence. First sentence."),
            ReaderTextBlock(4, "Second sentence."),
        ))
        assertEquals(3, locateQuote("First sentence.\nSecond sentence.", null, navigation))
    }

    @Test fun repeatedMultiBlockQuotesRemainUnresolvedDespiteLegacyBlockHint() {
        val navigation = ReaderNavigationContent(emptyList(), listOf(
            ReaderTextBlock(1, "First sentence."), ReaderTextBlock(2, "Second sentence."),
            ReaderTextBlock(4, "First sentence."), ReaderTextBlock(5, "Second sentence."),
        ))
        assertNull(locateQuote("First sentence.\nSecond sentence.", 1, navigation))
    }

    @Test fun highlightMatchesExactCharactersAndRejectsAmbiguity() {
        assertEquals(6..15, highlightTextRange("Alpha beta   end.", "beta end"))
        assertNull(highlightTextRange("word word", "word"))
        assertNull(highlightTextRange("one two", "three"))
        assertEquals(2..3, highlightTextRange("a 🧠 z", "🧠"))
        val nav = ReaderNavigationContent(emptyList(), listOf(
            ReaderTextBlock(1, "First sentence."), ReaderTextBlock(3, "Second sentence."),
            ReaderTextBlock(5, "Third sentence.")))
        val highlight = ReaderAnnotationEntity("a", "h", "sentence.\nSecond", "", 1, 0)
        val note = ReaderAnnotationEntity("a", "n", "Third", "Comentário", 5, 0)
        assertEquals(mapOf(1 to listOf("sentence."), 3 to listOf("Second")),
            readerHighlightFragments(listOf(highlight, note), nav))
    }

    @Test fun highlightRemovalRespectsAnchorAndNeverRemovesWrittenNotes() {
        val nav = ReaderNavigationContent(emptyList(), listOf(
            ReaderTextBlock(1, "First sentence."), ReaderTextBlock(3, "First sentence.")))
        val highlights = listOf(
            ReaderAnnotationEntity("a", "one", "First sentence.", "", 1, 0),
            ReaderAnnotationEntity("a", "other", "First sentence.", "", 3, 0),
            ReaderAnnotationEntity("a", "note", "First sentence.", "Comment", 1, 0),
        )
        assertEquals(listOf("one"), matchingReaderHighlightIds("First sentence.", 1, highlights, nav))
        assertEquals(listOf("one"), matchingReaderHighlightIds("sentence", 1, highlights, nav))
        assertEquals(listOf("other"), matchingReaderHighlightIds("sentence", 3, highlights, nav))
        assertTrue(matchingReaderHighlightIds("First sentence.", null, highlights, nav).isEmpty())
        assertTrue(matchingReaderHighlightIds("First sentence.", 1, listOf(highlights[2]), nav).isEmpty())
        val overlapping = highlights + ReaderAnnotationEntity("a", "overlap", "sentence.", "", 1, 0)
        assertTrue(matchingReaderHighlightIds("sentence", 1, overlapping, nav).isEmpty())
    }

    @Test fun speechSplitsAtWordsAndPreservesUnicodeAndAnchors() {
        val blocks = listOf(ReaderTextBlock(2, "Alpha beta gamma delta"), ReaderTextBlock(7, "🧠abcde"))
        val chunks = speechChunks(blocks, 8)
        assertTrue(chunks.all { it.text.length <= 8 })
        assertTrue(chunks.none { it.text.last().isHighSurrogate() })
        assertEquals("Alpha beta gamma delta", chunks.filter { it.item == 2 }.joinToString(" ") { it.text })
        assertEquals("🧠abcde", chunks.filter { it.item == 7 }.joinToString("") { it.text })
    }

    @Test fun annotationWireFormatHasIndependentIdsAndTombstones() {
        val annotation = ReaderAnnotationEntity("article", "note-1", "Quote", "Comment", 4, 123L)
        assertEquals(annotation, decodeAnnotation("article", "annotation.note-1", annotation.syncValue()))
        assertTrue(decodeAnnotation("article", "annotation.note-1", null)!!.deleted)
        assertNull(decodeAnnotation("article", "annotation.invalid/id", "{}"))
        assertNull(decodeAnnotation("article", "title", "not an annotation"))
    }
}
