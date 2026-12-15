package com.felipeserver.nous_readitlater

import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.parseMarkdown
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
