package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.markdown.State
import com.felipeserver.nous_readitlater.markdown.parseMarkdown
import org.intellij.markdown.ast.ASTNode
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReaderAstDiskCacheTest {
    @get:Rule val temp = TemporaryFolder()

    private val markdown = """
        # Heading

        *emphasis* and **bold** with [reference][ref].

        - first
          - nested
        - second

        | A | B |
        |---|---|
        | x | y |

        > Quotation

        ![alt](https://example.com/image.png)

        [ref]: https://example.com/article
    """.trimIndent()

    private fun parse(source: String = markdown) =
        parseMarkdown(source, referenceLinkHandler = ReaderReferenceLinks()) as State.Success

    private fun assertTree(expected: ASTNode, actual: ASTNode) {
        assertSame(expected.type, actual.type)
        assertEquals(expected.javaClass, actual.javaClass)
        assertEquals(expected.startOffset, actual.startOffset)
        assertEquals(expected.endOffset, actual.endOffset)
        assertEquals(expected.children.size, actual.children.size)
        expected.children.zip(actual.children).forEach { (left, right) ->
            assertSame(actual, right.parent)
            assertTree(left, right)
        }
    }

    @Test fun roundTripPreservesNodeIdentityOffsetsParentsAndReferences() {
        val directory = temp.newFolder()
        val original = parse()
        ReaderAstDiskCache(directory).save(markdown, original)
        val loaded = ReaderAstDiskCache(directory).load(markdown)
        assertNotNull("Expected a disk cache hit", loaded)
        assertEquals(markdown, loaded!!.content)
        assertTree(original.node, loaded.node)
        assertEquals(
            (original.referenceLinkHandler as ReaderReferenceLinks).snapshot(),
            (loaded.referenceLinkHandler as ReaderReferenceLinks).snapshot(),
        )
        assertTrue(loaded.linksLookedUp)
    }

    @Test fun pruneBoundsEntryCountAndKeepsTheNewestDocuments() {
        val directory = temp.newFolder()
        val cache = ReaderAstDiskCache(directory)
        val baseTime = System.currentTimeMillis() - 120_000L
        val sources = (0 until 160).map { index ->
            "# Entry $index\n\nBody [link][ref]\n\n[ref]: https://example.com/$index"
        }

        sources.forEachIndexed { index, source ->
            val existing = directory.listFiles().orEmpty().mapTo(mutableSetOf()) { it.name }
            cache.save(source, parse(source))
            val created = directory.listFiles().orEmpty().single { it.name !in existing }
            assertTrue("Expected to set deterministic cache recency", created.setLastModified(baseTime + index * 100L))
        }

        val files = directory.listFiles().orEmpty().filter { it.extension == "ast" }
        assertEquals(128, files.size)
        sources.take(32).forEach { assertNull(cache.load(it)) }
        sources.drop(32).forEach { assertNotNull(cache.load(it)) }
    }

    @Test fun damagedOrDifferentSourceIsNeverReused() {
        val directory = temp.newFolder()
        val cache = ReaderAstDiskCache(directory)
        cache.save(markdown, parse())
        assertNull(cache.load(markdown + " changed"))
        val file = directory.listFiles()!!.single()
        val bytes = file.readBytes()
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 1).toByte()
        file.writeBytes(bytes)
        assertNull(cache.load(markdown))
        assertFalse(file.exists())
    }
}
