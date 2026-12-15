package com.felipeserver.nous_readitlater

import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.parseMarkdown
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
