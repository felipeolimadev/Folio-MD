package com.felipeserver.nous_readitlater.sync

import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BoundedDirectoryPageTest {
    @get:Rule val temp = TemporaryFolder()

    private fun id(index: Int) = index.toString(16).padStart(64, '0')

    @Test fun lexicalPagesAreBoundedSortedAndResumeAfterCursor() {
        val directory = temp.newFolder("inbox")
        val names = (0 until 20).map { id(it) }
        names.asReversed().forEach { File(directory, it).writeText("receipt") }
        repeat(100) { File(directory, "marker-$it.retry").writeText("retry") }
        File(directory, id(99)).mkdirs()

        val first = requireNotNull(BoundedDirectoryPage.after(directory, "", 4) { it.matches(Regex("[0-9a-f]{64}")) })
        assertEquals(names.take(4), first.files.map { it.name })
        assertTrue(first.hasMore)

        val second = requireNotNull(BoundedDirectoryPage.after(directory, first.files.last().name, 4) {
            it.matches(Regex("[0-9a-f]{64}"))
        })
        assertEquals(names.drop(4).take(4), second.files.map { it.name })
        assertTrue(second.hasMore)

        val last = requireNotNull(BoundedDirectoryPage.after(directory, names[16], 4) {
            it.matches(Regex("[0-9a-f]{64}"))
        })
        assertEquals(names.drop(17), last.files.map { it.name })
        assertFalse(last.hasMore)
    }

    @Test fun oldestPageRetainsOnlyTheOldestMatchingFiles() {
        val directory = temp.newFolder("deferred")
        val names = (0 until 12).map { id(it) + ".json" }
        names.forEachIndexed { index, name ->
            File(directory, name).apply {
                writeText("stage")
                assertTrue(setLastModified(10_000L + index))
            }
        }
        repeat(100) { File(directory, "marker-$it.retry").writeText("retry") }

        val page = requireNotNull(BoundedDirectoryPage.oldest(directory, 4) { it.endsWith(".json") })
        assertEquals(names.take(4), page.files.map { it.name })
        assertTrue(page.hasMore)
    }

    @Test fun missingDirectoryProducesAnEmptyPage() {
        val page = requireNotNull(BoundedDirectoryPage.after(File(temp.root, "missing"), "", 4) { true })
        assertTrue(page.files.isEmpty())
        assertFalse(page.hasMore)
    }
}
