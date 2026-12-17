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
        assertEquals(2, store.cleanupOrphans(setOf(live), now) {
            it != guarded && store.deleteOrphan(it, now)
        })
        for (keep in listOf(live, tempLive, recent, unknown, guarded))
            assertTrue(File(temp.root, keep).exists())
        for (removed in listOf(orphan, interrupted))
            assertFalse(File(temp.root, removed).exists())
    }
}
