package com.felipeserver.nous_readitlater

import com.mikepenz.markdown.model.State
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ReaderMarkdownCacheTest {
    @Before fun reset() = ReaderMarkdownCache.clear()
    @After fun cleanup() = ReaderMarkdownCache.clear()

    @Test fun repeatedSourceReusesTheParsedTree() = runBlocking {
        val markdown = "# Article\n\nA **bold** and *italic* paragraph."
        val first = ReaderMarkdownCache.getOrParse(markdown)
        assertTrue(first is State.Success)
        assertSame(first, ReaderMarkdownCache.getOrParse(markdown))
        assertSame(first, ReaderMarkdownCache.peek(markdown))
    }

    @Test fun contentChangeDoesNotReuseAStaleTree() = runBlocking {
        val first = ReaderMarkdownCache.getOrParse("First version")
        val second = ReaderMarkdownCache.getOrParse("Second version")
        assertTrue(second is State.Success)
        assertNotSame(first, second)
        assertEquals("Second version", (second as State.Success).content)
    }

    @Test fun boundedCacheEvictsLeastRecentlyUsedEntries() = runBlocking {
        repeat(8) { ReaderMarkdownCache.getOrParse("Article $it") }
        ReaderMarkdownCache.peek("Article 0")
        ReaderMarkdownCache.getOrParse("Article 8")
        assertNotNull(ReaderMarkdownCache.peek("Article 0"))
        assertNull(ReaderMarkdownCache.peek("Article 1"))
    }
}
