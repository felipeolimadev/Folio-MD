package com.felipeserver.nous_readitlater.storage

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.rules.TemporaryFolder
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LibraryStorageInventoryTest {
    @get:Rule
    val temporary = TemporaryFolder()

    @Test
    fun countsRegularFilesAndNeverFollowsSymbolicLinks() {
        val root = temporary.newFolder("root")
        val target = temporary.newFolder("outside-target")
        Files.write(root.toPath().resolve("visible.bin"), byteArrayOf(1, 2, 3))
        Files.write(target.toPath().resolve("outside.bin"), ByteArray(128))
        Files.createSymbolicLink(root.toPath().resolve("linked-target"), target.toPath())

        val snapshot = LibraryStorageInventory.scan(
            listOf(LibraryStorageRoot(LibraryStorageCategory.APP_CACHE, root)),
        )
        val usage = snapshot.categories.single()

        assertEquals(3L, usage.bytes)
        assertEquals(1L, usage.fileCount)
        assertEquals(1L, usage.symlinkCount)
        assertEquals(1L, snapshot.totalSymlinkCount)
        assertTrue(usage.requiresReview)
        assertFalse(snapshot.isComplete)
    }

    @Test
    fun missingRootsAreReportedAsEmptyWithoutFailingTheInventory() {
        val missing = File(temporary.root, "not-created")
        val snapshot = LibraryStorageInventory.scan(
            listOf(LibraryStorageRoot(LibraryStorageCategory.OFFLINE_MEDIA, missing)),
        )

        assertFalse(snapshot.categories.single().rootExists)
        assertEquals(0L, snapshot.totalBytes)
        assertTrue(snapshot.isComplete)
    }

    @Test
    fun excludesKnownChildDirectoriesFromTheUnclassifiedFilesRoot() {
        val root = temporary.newFolder("files")
        val known = File(root, "sync-media").apply { mkdirs() }
        Files.write(known.toPath().resolve("persistent.bin"), ByteArray(7))
        Files.write(root.toPath().resolve("other.bin"), ByteArray(2))

        val usage = LibraryStorageInventory.scan(
            listOf(
                LibraryStorageRoot(
                    category = LibraryStorageCategory.OTHER_PRIVATE_FILES,
                    directory = root,
                    excludedChildNames = setOf("sync-media"),
                ),
            ),
        ).categories.single()

        assertEquals(2L, usage.bytes)
        assertEquals(1L, usage.fileCount)
        assertEquals(0L, usage.symlinkCount)
    }

    @Test
    fun excludedSymlinkRootsAreNotCountedTwice() {
        val filesRoot = temporary.newFolder("files-root")
        val target = temporary.newFolder("media-target")
        Files.write(target.toPath().resolve("offline.bin"), ByteArray(32))
        Files.createSymbolicLink(filesRoot.toPath().resolve("sync-media"), target.toPath())

        val snapshot = LibraryStorageInventory.scan(
            listOf(
                LibraryStorageRoot(
                    LibraryStorageCategory.OFFLINE_MEDIA,
                    File(filesRoot, "sync-media"),
                ),
                LibraryStorageRoot(
                    LibraryStorageCategory.OTHER_PRIVATE_FILES,
                    filesRoot,
                    excludedChildNames = setOf("sync-media"),
                ),
            ),
        )

        assertEquals(1L, snapshot.categories[0].symlinkCount)
        assertEquals(0L, snapshot.categories[1].symlinkCount)
        assertEquals(1L, snapshot.categories.sumOf { it.symlinkCount })
    }

    @Test
    fun scanStopsAtThePerRootEntryLimitAndMarksTheEstimateIncomplete() {
        val root = temporary.newFolder("large-root")
        repeat(20) { index ->
            Files.write(root.toPath().resolve("$index.bin"), byteArrayOf(index.toByte()))
        }

        val usage = LibraryStorageInventory.scan(
            listOf(LibraryStorageRoot(LibraryStorageCategory.APP_CACHE, root)),
            maxEntriesPerRoot = 5,
        ).categories.single()

        assertTrue(usage.truncated)
        assertEquals(listOf(LibraryStorageCategory.APP_CACHE), LibraryStorageInventory.scan(
            listOf(LibraryStorageRoot(LibraryStorageCategory.APP_CACHE, root)),
            maxEntriesPerRoot = 5,
        ).truncatedCategories)
        assertEquals(4L, usage.fileCount)
        assertEquals(4L, usage.bytes)
        assertTrue(usage.requiresReview)
    }

    @Test
    fun inventoryTotalsSaturateInsteadOfOverflowing() {
        val snapshot = LibraryStorageInventorySnapshot(
            categories = listOf(
                LibraryStorageUsage(
                    LibraryStorageCategory.DATABASE,
                    true, Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE, false,
                ),
                LibraryStorageUsage(
                    LibraryStorageCategory.APP_CACHE, true, 1L, 1L, 1L, 1L, false,
                ),
            ),
        )

        assertEquals(Long.MAX_VALUE, snapshot.totalBytes)
        assertEquals(Long.MAX_VALUE, snapshot.totalFiles)
        assertEquals(Long.MAX_VALUE, snapshot.totalSymlinkCount)
        assertEquals(Long.MAX_VALUE, snapshot.totalUnreadableCount)
        assertFalse(snapshot.isComplete)
    }

    @Test
    fun contextRootsAreDisjointAndClassifyPersistentVersusRegenerableData() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val roots = LibraryStorageInventory.roots(context)
        val paths = roots.map { it.directory.toPath().toAbsolutePath().normalize() }

        assertEquals(roots.size, roots.map { it.category }.distinct().size)
        assertEquals(paths.size, paths.distinct().size)
        assertTrue(roots.any { it.category == LibraryStorageCategory.DATABASE })
        assertTrue(roots.any { it.category == LibraryStorageCategory.ARTICLE_SNAPSHOTS })
        assertTrue(roots.any { it.category == LibraryStorageCategory.OFFLINE_MEDIA })
        assertTrue(roots.any { it.category == LibraryStorageCategory.SYNC_JOURNAL })
        assertEquals(
            StorageCleanupPolicy.SAFE_CACHE,
            LibraryStorageCategory.APP_CACHE.cleanupPolicy,
        )
        assertEquals(
            StorageCleanupPolicy.USER_CONFIRMATION,
            LibraryStorageCategory.ARTICLE_PREVIEWS.cleanupPolicy,
        )
        listOf(
            LibraryStorageCategory.DATABASE,
            LibraryStorageCategory.ARTICLE_SNAPSHOTS,
            LibraryStorageCategory.OFFLINE_MEDIA,
            LibraryStorageCategory.SYNC_JOURNAL,
            LibraryStorageCategory.PRIVATE_SETTINGS,
            LibraryStorageCategory.NO_BACKUP,
            LibraryStorageCategory.OTHER_PRIVATE_FILES,
        ).forEach { category ->
            assertEquals(StorageCleanupPolicy.NEVER_AUTOMATIC, category.cleanupPolicy)
        }
        val unclassified = roots.single { it.category == LibraryStorageCategory.OTHER_PRIVATE_FILES }
        assertTrue(
            unclassified.excludedChildNames.containsAll(
                setOf("capture-snapshots", "sync-media", "article-previews", "drive-v2"),
            ),
        )
    }
}
