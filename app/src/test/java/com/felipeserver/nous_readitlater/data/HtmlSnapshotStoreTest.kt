package com.felipeserver.nous_readitlater.data

import java.io.File
import java.util.UUID
import java.util.zip.GZIPOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class HtmlSnapshotStoreTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun missingCorruptOversizedAndInvalidPathsDoNotEscapeRead() {
        val store = HtmlSnapshotStore(temp.root)
        val name = store.write(UUID.randomUUID().toString(), "<p>ação</p>")
        assertEquals("<p>ação</p>", store.read(name))
        assertNull(store.read("../outside.html.gz"))
        File(temp.root, name).writeText("not gzip")
        assertNull(store.read(name))
        GZIPOutputStream(File(temp.root, name).outputStream()).use { out ->
            val chunk = ByteArray(1024 * 1024)
            repeat(31) { out.write(chunk) }
        }
        assertNull(store.read(name))
        store.delete(name)
        assertNull(store.read(name))
    }

    @Test fun cleanupRetainsReferencedRecentAndUnknownFiles() = runBlocking {
        val store = HtmlSnapshotStore(temp.root)
        val now = System.currentTimeMillis()
        fun old(name: String): String {
            File(temp.root, name).writeText("fixture")
            assertTrue(File(temp.root, name).setLastModified(now - HtmlSnapshotStore.GRACE_MILLIS - 1000))
            return name
        }
        fun name() = UUID.randomUUID().toString() + ".html.gz"
        val live = old(name())
        val tempLive = old("$live.tmp")
        val orphan = old(name())
        val interrupted = old(name() + ".tmp")
        val recent = name().also { File(temp.root, it).writeText("recent") }
        val unknown = old("foreign.txt")
        val guarded = old(name())
        assertEquals(2, store.cleanupOrphans(now, referencedNames = { names -> setOf(live).intersect(names.toSet()) }) {
            it != guarded && store.deleteOrphan(it, now)
        })
        for (keep in listOf(live, tempLive, recent, unknown, guarded))
            assertTrue(File(temp.root, keep).exists())
        for (removed in listOf(orphan, interrupted))
            assertFalse(File(temp.root, removed).exists())
    }

    @Test fun boundedSweepsReachLaterOrphansDespiteRepeatedRemovalFailures() = runBlocking {
        val store = HtmlSnapshotStore(temp.root)
        val now = System.currentTimeMillis()
        val names = (0 until 360).map { index ->
            val name = "00000000-0000-0000-0000-" + index.toString(16).padStart(12, '0') + ".html.gz"
            File(temp.root, name).apply {
                writeText("fixture")
                assertTrue(setLastModified(now - HtmlSnapshotStore.GRACE_MILLIS - 1000))
            }
            name
        }
        val blocked = names.take(32).toSet()
        val referenced = names.subList(32, 312).toSet()
        val removable = names.drop(312).toSet()
        val attempts = mutableSetOf<String>()
        var removed = 0
        repeat(5) {
            var checked = 0
            removed += store.cleanupOrphans(now, referencedNames = { page ->
                assertTrue(page.size <= HtmlSnapshotStore.MAX_VISITED * 2)
                referenced.intersect(page.toSet())
            }) { name ->
                checked++
                attempts += name
                name !in blocked && store.deleteOrphan(name, now)
            }
            assertTrue(checked <= HtmlSnapshotStore.MAX_CANDIDATES)
        }
        assertEquals(removable.size, removed)
        assertEquals(blocked + removable, attempts)
        assertTrue((blocked + referenced).all { File(temp.root, it).isFile })
        assertTrue(removable.none { File(temp.root, it).exists() })
    }


    @Test fun lookupIncludesBothTemporaryAndFinalNamesAndSkipsEmptyPages() = runBlocking {
        val store = HtmlSnapshotStore(temp.root)
        val now = System.currentTimeMillis()
        assertEquals(0, store.cleanupOrphans(now, { error("empty directory") }) { error("empty directory") })
        val live = UUID.randomUUID().toString() + ".html.gz"
        val temporary = File(temp.root, "$live.tmp")
        temporary.writeText("fixture")
        assertTrue(temporary.setLastModified(now - HtmlSnapshotStore.GRACE_MILLIS - 1000))
        assertEquals(0, store.cleanupOrphans(now, { names ->
            assertEquals(setOf(live, "$live.tmp"), names.toSet())
            setOf(live)
        }) { error("referenced temporary") })
        assertTrue(temporary.isFile)
    }


    @Test fun checkpointResumesAfterStoreRecreationAndWraps() = runBlocking {
        val now = System.currentTimeMillis()
        var saved: String? = null
        val names = (0 until 33).map { i ->
            val name = "00000000-0000-0000-0000-" + i.toString(16).padStart(12, '0') + ".html.gz"
            File(temp.root, name).apply {
                writeText("fixture")
                assertTrue(setLastModified(now - HtmlSnapshotStore.GRACE_MILLIS - 1000))
            }
            name
        }
        fun reopen() = HtmlSnapshotStore(temp.root, { saved }, { saved = it })
        val first = mutableListOf<String>()
        reopen().cleanupOrphans(now, { emptySet() }) { first += it; false }
        assertEquals(names.take(32), first)
        assertEquals(names[31], saved)
        val second = mutableListOf<String>()
        reopen().cleanupOrphans(now, { emptySet() }) { second += it; false }
        assertEquals(listOf(names.last()), second)
        assertNull(saved)
    }


    @Test fun directoryEnumerationUsesBoundedLexicalPagesRegardlessOfCreationOrder() = runBlocking {
        val store = HtmlSnapshotStore(temp.root)
        val now = System.currentTimeMillis()
        val names = (0 until 400).map { index ->
            "00000000-0000-0000-0000-" + index.toString(16).padStart(12, '0') + ".html.gz"
        }
        names.asReversed().forEach { name ->
            File(temp.root, name).apply {
                writeText("fixture")
                assertTrue(setLastModified(now - HtmlSnapshotStore.GRACE_MILLIS - 1000))
            }
        }

        val first = mutableListOf<String>()
        store.cleanupOrphans(now, referencedNames = { page ->
            assertTrue(page.size <= HtmlSnapshotStore.MAX_VISITED * 2)
            emptySet()
        }) { first += it; false }
        assertEquals(names.take(HtmlSnapshotStore.MAX_CANDIDATES), first)

        val second = mutableListOf<String>()
        store.cleanupOrphans(now, referencedNames = { page ->
            assertTrue(page.size <= HtmlSnapshotStore.MAX_VISITED * 2)
            emptySet()
        }) { second += it; false }
        assertEquals(names.drop(HtmlSnapshotStore.MAX_CANDIDATES).take(HtmlSnapshotStore.MAX_CANDIDATES), second)
    }

}
