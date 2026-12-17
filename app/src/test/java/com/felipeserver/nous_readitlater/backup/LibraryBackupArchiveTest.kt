package com.felipeserver.nous_readitlater.backup

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class LibraryBackupArchiveTest {
    @get:Rule val temporary = TemporaryFolder()

    private val metadata = LibraryBackupArchive.Metadata(
        createdAt = 1_765_000_000_000L,
        appVersion = "1.0.19",
        databaseVersion = 15,
    )

    @Test fun createAndVerifyRoundTripWithSortedManifestAndSha256() {
        val article = """{"id":"article-1","title":"Saved"}""".encodeToByteArray()
        val media = byteArrayOf(1, 2, 3, 4, 5)
        val destination = File(temporary.root, "folio-backup.zip")

        val manifest = LibraryBackupArchive.create(
            destination,
            metadata,
            listOf(source("media/01.bin", media), source("articles/article-1.json", article)),
        )

        assertTrue(destination.isFile)
        assertEquals(listOf("articles/article-1.json", "media/01.bin"), manifest.entries.map { it.name })
        assertEquals(manifest, LibraryBackupArchive.verify(destination))
        assertEquals(sha256(article), manifest.entries.first().sha256)
        assertEquals(sha256(media), manifest.entries.last().sha256)
    }

    @Test fun emptyLibraryCanProduceManifestOnlyArchive() {
        val destination = File(temporary.root, "empty.zip")

        val manifest = LibraryBackupArchive.create(destination, metadata, emptyList())

        assertTrue(destination.isFile)
        assertTrue(manifest.entries.isEmpty())
        assertEquals(manifest, LibraryBackupArchive.verify(destination))
    }

    @Test fun rejectsUnsafeAndReservedEntryNamesBeforeOpeningSources() {
        val invalid = listOf(
            "../outside.json", "/absolute.json", "a//b.json", "a/../b.json",
            "a/./b.json", "manifest.json", "C:/drive.json", "a\\b.json", "folder/",
        )
        invalid.forEach { name ->
            var opened = false
            val result = runCatching {
                LibraryBackupArchive.create(
                    File(temporary.root, "bad-${invalid.indexOf(name)}.zip"),
                    metadata,
                    listOf(LibraryBackupArchive.Source(name, 0) {
                        opened = true
                        ByteArrayInputStream(byteArrayOf())
                    }),
                )
            }
            assertTrue("Expected rejection for $name", result.isFailure)
            assertFalse("Source should not be opened for $name", opened)
        }
    }

    @Test fun rejectsDuplicateNamesAndSizeLimitsBeforeOpeningSources() {
        var opened = false
        val duplicate = runCatching {
            LibraryBackupArchive.create(
                File(temporary.root, "duplicate.zip"),
                metadata,
                listOf(source("articles/a.json", byteArrayOf(1)), source("articles/a.json", byteArrayOf(2))),
            )
        }
        assertTrue(duplicate.isFailure)

        val tooLarge = runCatching {
            LibraryBackupArchive.create(
                File(temporary.root, "large.zip"),
                metadata,
                listOf(LibraryBackupArchive.Source(
                    "media/large.bin", LibraryBackupArchive.MAX_ENTRY_BYTES + 1,
                ) {
                    opened = true
                    ByteArrayInputStream(byteArrayOf())
                }),
            )
        }
        assertTrue(tooLarge.isFailure)
        assertFalse(opened)

        val overTotal = runCatching {
            LibraryBackupArchive.create(
                File(temporary.root, "total-too-large.zip"),
                metadata,
                (0 until 17).map { index ->
                    LibraryBackupArchive.Source(
                        "media/$index.bin", LibraryBackupArchive.MAX_ENTRY_BYTES,
                    ) {
                        opened = true
                        ByteArrayInputStream(byteArrayOf())
                    }
                },
            )
        }
        assertTrue(overTotal.isFailure)
        assertFalse(opened)
    }

    @Test fun changedSourceBetweenPreflightAndWriteIsNotPublished() {
        var openCount = 0
        val changing = LibraryBackupArchive.Source("articles/a.json", 1) {
            openCount++
            ByteArrayInputStream(byteArrayOf(openCount.toByte()))
        }
        val destination = File(temporary.root, "changing.zip")

        val result = runCatching {
            LibraryBackupArchive.create(destination, metadata, listOf(changing))
        }

        assertTrue(result.isFailure)
        assertFalse(destination.exists())
        assertEquals(2, openCount)
        assertTrue(temporary.root.listFiles().orEmpty().none { it.name.endsWith(".tmp") })
    }

    @Test fun fileSourceRejectsSymlink() {
        val original = File(temporary.root, "original.json").apply { writeText("{}") }
        val link = File(temporary.root, "linked.json")
        val created = runCatching {
            java.nio.file.Files.createSymbolicLink(link.toPath(), original.toPath())
        }
        if (created.isFailure) return
        assertTrue(runCatching {
            LibraryBackupArchive.fileSource("articles/link.json", link)
        }.isFailure)
    }

    @Test fun verifyRejectsDigestMismatchAndUnlistedEntries() {
        val bytes = byteArrayOf(1, 2, 3)
        val mismatch = File(temporary.root, "mismatch.zip")
        writeArchive(
            mismatch,
            manifest(listOf(entry("articles/a.json", bytes.size.toLong(), "0".repeat(64)))),
            listOf("articles/a.json" to bytes),
        )
        assertTrue(runCatching { LibraryBackupArchive.verify(mismatch) }.isFailure)

        val extra = File(temporary.root, "extra.zip")
        writeArchive(extra, manifest(emptyList()), listOf("unexpected.bin" to bytes))
        assertTrue(runCatching { LibraryBackupArchive.verify(extra) }.isFailure)
    }

    @Test fun verifyRejectsMissingEntriesAndUnsafeManifestPaths() {
        val missing = File(temporary.root, "missing.zip")
        writeArchive(
            missing,
            manifest(listOf(entry("articles/a.json", 1, sha256(byteArrayOf(1))))),
            emptyList(),
        )
        assertTrue(runCatching { LibraryBackupArchive.verify(missing) }.isFailure)

        val traversal = File(temporary.root, "traversal.zip")
        writeArchive(
            traversal,
            manifest(listOf(entry("../outside.json", 1, sha256(byteArrayOf(1))))),
            listOf("../outside.json" to byteArrayOf(1)),
        )
        assertTrue(runCatching { LibraryBackupArchive.verify(traversal) }.isFailure)
    }

    @Test fun verifyRejectsUnexpectedFirstEntryAndOversizedPayload() {
        val noManifest = File(temporary.root, "no-manifest.zip")
        writeArchive(noManifest, null, listOf("articles/a.json" to byteArrayOf(1)))
        assertTrue(runCatching { LibraryBackupArchive.verify(noManifest) }.isFailure)

        val oversized = File(temporary.root, "oversized.zip")
        writeArchive(
            oversized,
            manifest(listOf(entry("articles/a.json", 1, sha256(byteArrayOf(1))))),
            listOf("articles/a.json" to byteArrayOf(1, 2)),
        )
        assertTrue(runCatching { LibraryBackupArchive.verify(oversized) }.isFailure)
    }

    @Test fun createNeverOverwritesAnExistingDestination() {
        val destination = File(temporary.root, "existing.zip").apply { writeText("keep") }

        val result = runCatching {
            LibraryBackupArchive.create(destination, metadata, listOf(source("articles/a.json", byteArrayOf(1))))
        }

        assertTrue(result.isFailure)
        assertEquals("keep", destination.readText())
    }

    private fun source(name: String, bytes: ByteArray) =
        LibraryBackupArchive.Source(name, bytes.size.toLong()) { ByteArrayInputStream(bytes) }

    private fun entry(name: String, size: Long, hash: String) =
        JSONObject().put("name", name).put("size", size).put("sha256", hash)

    private fun manifest(entries: List<JSONObject>): ByteArray =
        JSONObject()
            .put("format", LibraryBackupArchive.FORMAT_ID)
            .put("version", LibraryBackupArchive.FORMAT_VERSION)
            .put("createdAt", metadata.createdAt)
            .put("appVersion", metadata.appVersion)
            .put("databaseVersion", metadata.databaseVersion)
            .put("entryCount", entries.size)
            .put("entries", JSONArray(entries))
            .toString()
            .encodeToByteArray()

    private fun writeArchive(file: File, manifest: ByteArray?, entries: List<Pair<String, ByteArray>>) {
        ZipOutputStream(file.outputStream()).use { zip ->
            if (manifest != null) {
                zip.putNextEntry(ZipEntry(LibraryBackupArchive.MANIFEST_NAME))
                zip.write(manifest)
                zip.closeEntry()
            }
            entries.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }

    private fun sha256(bytes: ByteArray): String = java.security.MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
