package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.felipeserver.nous_readitlater.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DriveLateMediaReceiverTest {
    @get:Rule val temporary = TemporaryFolder()

    private fun image(): SyncLocalImage {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        return try {
            SyncLocalImage("https://example.com/p.png", "image/png", ByteArrayOutputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                it.toByteArray()
            })
        } finally { bitmap.recycle() }
    }

    private data class Wire(val ref: DriveFileRef, val descriptor: DriveLateMedia,
        val descriptorBytes: ByteArray, val pack: ByteArray)

    private fun wire(article: String, image: SyncLocalImage, revision: Long = 2L, operation: String = "body"): Wire {
        val pack = DriveV2Codec.mediaPack(listOf(image))
        val descriptor = DriveLateMedia(article, revision, operation, image.originalRef,
            image.mimeType, DriveV2Codec.hash(image.bytes), "pack-" + article, DriveV2Codec.hash(pack))
        val bytes = descriptor.encode()
        return Wire(DriveFileRef("descriptor-" + article, DriveLateMedia.PREFIX + DriveV2Codec.hash(bytes)),
            descriptor, bytes, pack)
    }

    @Test fun outOfOrderMediaSurvivesReceiverReopenAndRestoresOnlyCurrentBody() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val prefs = context.getSharedPreferences("receiver-test-${UUID.randomUUID()}", Context.MODE_PRIVATE)
        val repo = ArticleRepository(context, db.articleDao(), emptyList(), database = db, syncPreferences = prefs)
        val account = "account-a"
        val article = UUID.randomUUID().toString()
        val image = image()
        val wire = wire(article, image)
        val store = SyncMediaStore(context)
        var packRequests = 0
        var descriptorRequests = 0
        fun receiver() = DriveLateMediaReceiver(temporary.root, account, get = { id ->
            if (id == wire.ref.id) { descriptorRequests++; wire.descriptorBytes }
            else { assertEquals(wire.descriptor.packId, id); packRequests++; wire.pack }
        }, active = {}, classify = { repo.classifyLateMedia(account, it) },
            restore = { descriptor, bytes -> repo.restoreLateSyncImage(account, descriptor, bytes) })
        try {
            repo.beginSync(account)
            receiver().record(wire.ref)
            assertEquals(0, receiver().replay("").failures)
            assertEquals(0, packRequests)
            assertNull(db.articleDao().getArticle(article))
            repo.applyRemoteSync(account, listOf(SyncChange(article, "body", 2L, mapOf(
                "title" to "Saved", "sourceKind" to "link",
                "primaryMarkdown" to "![Image](${image.originalRef})", "createdAt" to "1"))))
            assertNotNull(db.articleDao().getArticle(article))
            assertEquals(0, receiver().replay("").failures)
            assertEquals(1, packRequests)
            assertArrayEquals(image.bytes, store.resolveFile(article, image.originalRef)?.readBytes())
            receiver().record(wire.ref)
            assertEquals(0, receiver().replay("").failures)
            assertEquals(2, descriptorRequests)
            assertEquals(1, packRequests)
            assertTrue(repo.readPendingSync(account).isEmpty())
            repo.applyRemoteSync(account, listOf(SyncChange(article, "delete", 3L, mapOf("deleted" to "true"))))
            assertEquals(LateMediaDisposition.Stale, repo.classifyLateMedia(account, wire.descriptor))
        } finally { db.close() }
    }

    @Test fun failedPackRemainsDurableAndOtherObjectsProgress() = runBlocking {
        val image = image()
        val first = wire("a", image)
        val second = wire("b", image)
        val restored = mutableSetOf<String>()
        var fail = true
        fun receiver() = DriveLateMediaReceiver(temporary.root, "account-a", get = { id ->
            when (id) {
                first.ref.id -> first.descriptorBytes
                second.ref.id -> second.descriptorBytes
                first.descriptor.packId -> {
                    if (fail) throw DriveApiException(503, "offline")
                    first.pack
                }
                second.descriptor.packId -> second.pack
                else -> error("unexpected")
            }
        }, active = {}, classify = { LateMediaDisposition.Ready },
            restore = { descriptor, _ -> restored += descriptor.articleId; true })
        receiver().record(first.ref)
        receiver().record(second.ref)
        assertEquals(1, receiver().replay("").failures)
        assertEquals(setOf("b"), restored)
        fail = false
        assertEquals(0, receiver().replay("").failures)
        assertEquals(setOf("a", "b"), restored)
    }

    @Test fun staleOrAlreadyPresentDoesNotFetchPackAndAccountsDoNotShareInbox() = runBlocking {
        val wire = wire("a", image())
        var requests = 0
        fun receiver(account: String) = DriveLateMediaReceiver(temporary.root, account,
            get = { id -> assertEquals(wire.ref.id, id); requests++; wire.descriptorBytes },
            active = {}, classify = { LateMediaDisposition.Stale }, restore = { _, _ -> error("must not restore") })
        receiver("a").record(wire.ref)
        receiver("b").replay("")
        assertEquals(0, requests)
        receiver("a").replay("")
        receiver("a").record(wire.ref)
        receiver("a").replay("")
        assertEquals(1, requests)
    }

    @Test fun corruptImmutablePackIsQuarantinedWithoutBlockingValidImage() = runBlocking {
        val bad = wire("bad", image())
        val good = wire("good", image())
        var badRequests = 0
        val restored = mutableSetOf<String>()
        fun receiver() = DriveLateMediaReceiver(temporary.root, "account", get = { id ->
            when (id) {
                bad.ref.id -> bad.descriptorBytes
                good.ref.id -> good.descriptorBytes
                bad.descriptor.packId -> { badRequests++; byteArrayOf(1, 2, 3) }
                good.descriptor.packId -> good.pack
                else -> error("unexpected")
            }
        }, active = {}, classify = { LateMediaDisposition.Ready },
            restore = { descriptor, _ -> restored += descriptor.articleId; true })
        receiver().record(bad.ref)
        receiver().record(good.ref)
        val result = receiver().replay("")
        assertEquals(0, result.failures)
        assertEquals(1, result.quarantined)
        assertEquals(setOf("good"), restored)
        receiver().record(bad.ref)
        assertEquals(0, receiver().replay("").failures)
        assertEquals(1, badRequests)
    }


    @Test fun auditRequeuesMissingRasterWithoutRedownloadingDescriptor() = runBlocking {
        val wire = wire("a", image())
        var present = false
        var descriptors = 0
        var packs = 0
        fun receiver() = DriveLateMediaReceiver(temporary.root, "a", get = { id ->
            if (id == wire.ref.id) { descriptors++; wire.descriptorBytes }
            else { assertEquals(wire.descriptor.packId, id); packs++; wire.pack }
        }, active = {}, classify = {
            if (present) LateMediaDisposition.Present else LateMediaDisposition.Ready
        }, restore = { _, _ -> present = true; true })
        receiver().record(wire.ref)
        assertEquals(0, receiver().replay("").failures)
        assertTrue(present)
        assertEquals(0, receiver().auditCompleted("").failures)
        receiver().replay("")
        assertEquals(1, descriptors)
        assertEquals(1, packs)
        present = false
        assertEquals(0, receiver().auditCompleted("").failures)
        assertEquals(0, receiver().replay("").failures)
        assertTrue(present)
        assertEquals(1, descriptors)
        assertEquals(2, packs)
    }

    @Test fun legacyReceiptIsReconciledOnceAndStaleReceiptDoesNotRestore() = runBlocking {
        val wire = wire("a", image())
        val dir = java.io.File(temporary.root, DriveV2Codec.hash("a".encodeToByteArray()))
        val receipt = java.io.File(java.io.File(dir, "completed"), DriveV2Codec.hash(wire.ref.id.encodeToByteArray()))
        DriveV2Codec.atomicWrite(receipt, org.json.JSONObject().put("id", wire.ref.id)
            .put("name", wire.ref.name).toString().encodeToByteArray())
        var requests = 0
        val receiver = DriveLateMediaReceiver(temporary.root, "a", get = { id ->
            assertEquals(wire.ref.id, id); requests++; wire.descriptorBytes
        }, active = {}, classify = { LateMediaDisposition.Stale }, restore = { _, _ -> error("must not restore") })
        assertEquals(0, receiver.auditCompleted("").failures)
        assertEquals(0, receiver.replay("").failures)
        assertEquals(1, requests)
        assertTrue(receipt.isFile)
        assertEquals(0, receiver.auditCompleted("").failures)
        receiver.record(wire.ref)
        receiver.replay("")
        assertEquals(1, requests)
    }


    @Test fun missingPackUsesDurableBackoffAndRecoversWhenAvailable() = runBlocking {
        val wire = wire("a", image())
        var clock = 100000L
        var missing = true
        var descriptors = 0
        var packs = 0
        var restored = false
        fun receiver() = DriveLateMediaReceiver(temporary.root, "a", get = { id ->
            if (id == wire.ref.id) {
                descriptors++
                wire.descriptorBytes
            } else {
                packs++
                if (missing) throw DriveApiException(404, "not found")
                wire.pack
            }
        }, active = {}, classify = { LateMediaDisposition.Ready },
            restore = { _, _ -> restored = true; true }, now = { clock })
        receiver().record(wire.ref)
        val first = receiver().replay("")
        assertEquals(0, first.failures)
        assertEquals(1, first.deferred)
        assertEquals(1, descriptors)
        assertEquals(1, packs)
        assertEquals(1, receiver().replay("").deferred)
        assertEquals(1, packs)
        clock += DriveLateMediaReceiver.MISSING_DELAY
        assertEquals(1, receiver().replay("").deferred)
        assertEquals(1, descriptors)
        assertEquals(2, packs)
        missing = false
        clock += DriveLateMediaReceiver.MISSING_DELAY
        assertEquals(1, receiver().replay("").deferred)
        assertFalse(restored)
        clock += DriveLateMediaReceiver.MISSING_DELAY
        assertEquals(0, receiver().replay("").deferred)
        assertTrue(restored)
        assertEquals(3, packs)
        assertEquals(1, descriptors)
    }

    @Test fun authorizationErrorIsNotMistakenForMissingObject() = runBlocking {
        val wire = wire("a", image())
        val receiver = DriveLateMediaReceiver(temporary.root, "a",
            get = { throw DriveAuthorizationException(403, "consent required") },
            active = {}, classify = { LateMediaDisposition.Ready },
            restore = { _, _ -> error("must not restore") })
        receiver.record(wire.ref)
        assertTrue(runCatching { receiver.replay("") }.exceptionOrNull() is DriveAuthorizationException)
    }

    @Test fun terminalReceiptCompactsWithoutLosingDeduplication() = runBlocking {
        val wire = wire("a", image())
        val dir = java.io.File(temporary.root, DriveV2Codec.hash("a".encodeToByteArray()))
        val key = DriveV2Codec.hash(wire.ref.id.encodeToByteArray())
        val receipt = java.io.File(java.io.File(dir, "completed"), key)
        DriveV2Codec.atomicWrite(receipt, org.json.JSONObject().put("terminal", true)
            .put("id", wire.ref.id).put("name", wire.ref.name).toString().encodeToByteArray())
        var requests = 0
        val receiver = DriveLateMediaReceiver(temporary.root, "a", get = {
            requests++
            error("must not download")
        }, active = {}, classify = { LateMediaDisposition.Stale },
            restore = { _, _ -> error("must not restore") })
        assertEquals(0, receiver.auditCompleted("").failures)
        assertTrue(receipt.isFile)
        assertEquals(0L, receipt.length())
        receiver.record(wire.ref)
        assertEquals(0, receiver.replay("").failures)
        assertEquals(0, requests)
    }


    @Test fun terminalReceiptRetentionIsBoundedAndRediscoveredStaleMediaIsReclassified() = runBlocking {
        val account = "retention-account"
        val now = 100L * 24 * 60 * 60 * 1000
        val day = 24L * 60 * 60 * 1000
        val staleWire = wire("stale", image())
        val healthyWire = wire("healthy", image())
        val accountDirectory = java.io.File(temporary.root, DriveV2Codec.hash(account.encodeToByteArray()))
        val completed = java.io.File(accountDirectory, "completed").apply { mkdirs() }
        val staleKey = DriveV2Codec.hash(staleWire.ref.id.encodeToByteArray())
        val healthyKey = DriveV2Codec.hash(healthyWire.ref.id.encodeToByteArray())
        val recentKey = "%064x".format(900_000)
        val symlinkKey = "%064x".format(900_001)
        val oldMarkers = mutableListOf<java.io.File>()
        val staleTerminal = java.io.File(completed, staleKey).apply {
            writeBytes(byteArrayOf())
            setLastModified(now - 32 * day)
            oldMarkers += this
        }
        var candidate = 1L
        while (oldMarkers.size < 40) {
            val key = "%064x".format(candidate++)
            if (key == staleKey || key == healthyKey || key == recentKey || key == symlinkKey) continue
            val file = java.io.File(completed, key)
            file.writeBytes(byteArrayOf())
            file.setLastModified(now - 31 * day)
            oldMarkers += file
        }
        val recentTerminal = java.io.File(completed, recentKey).apply {
            writeBytes(byteArrayOf())
            setLastModified(now - day)
        }
        val symlinkTarget = java.io.File(temporary.root, "terminal-target").apply {
            writeBytes(byteArrayOf())
            setLastModified(now - 31 * day)
        }
        val terminalSymlink = java.io.File(completed, symlinkKey).apply {
            java.nio.file.Files.createSymbolicLink(toPath(), symlinkTarget.toPath())
        }
        val healthyReceipt = java.io.File(completed, healthyKey).apply {
            DriveV2Codec.atomicWrite(this, org.json.JSONObject()
                .put("id", healthyWire.ref.id)
                .put("name", healthyWire.ref.name)
                .put("descriptor", Base64.getEncoder().encodeToString(healthyWire.descriptorBytes))
                .put("terminal", false).toString().encodeToByteArray())
            setLastModified(now - 60 * day)
        }
        var descriptorRequests = 0
        var packRequests = 0
        val receiver = DriveLateMediaReceiver(temporary.root, account, get = { id ->
            if (id == staleWire.ref.id) {
                descriptorRequests++
                staleWire.descriptorBytes
            } else {
                packRequests++
                error("stale media must not fetch its pack")
            }
        }, active = {}, classify = {
            if (it.articleId == "stale") LateMediaDisposition.Stale else LateMediaDisposition.Present
        }, restore = { _, _ -> error("terminal stale media must not restore") }, now = { now })

        assertEquals(0, receiver.auditCompleted("").failures)
        assertEquals(8, oldMarkers.count { it.exists() })
        assertTrue(recentTerminal.exists())
        assertTrue(healthyReceipt.exists())
        assertTrue(java.nio.file.Files.isSymbolicLink(terminalSymlink.toPath()))
        assertTrue(symlinkTarget.exists())
        assertEquals(0, receiver.auditCompleted("").failures)
        assertEquals(0, oldMarkers.count { it.exists() })
        assertTrue(recentTerminal.exists())
        assertTrue(healthyReceipt.exists())
        assertTrue(java.nio.file.Files.isSymbolicLink(terminalSymlink.toPath()))
        assertTrue(symlinkTarget.exists())

        receiver.record(staleWire.ref)
        assertEquals(0, receiver.replay("").failures)
        assertEquals(1, descriptorRequests)
        assertEquals(0, packRequests)
        assertTrue(staleTerminal.isFile)
        assertEquals(0L, staleTerminal.length())
    }

    @Test fun terminalReceiptPruningNeverTraversesSymlinkedCompletedDirectory() = runBlocking {
        val account = "symlinked-completed"
        val now = 100L * 24 * 60 * 60 * 1000
        val day = 24L * 60 * 60 * 1000
        val accountDirectory = java.io.File(temporary.root,
            DriveV2Codec.hash(account.encodeToByteArray())).apply { mkdirs() }
        val targetDirectory = java.io.File(temporary.root, "external-completed").apply { mkdirs() }
        val healthyWire = wire("symlinked", image())
        val receipt = java.io.File(targetDirectory,
            DriveV2Codec.hash(healthyWire.ref.id.encodeToByteArray())).apply {
            DriveV2Codec.atomicWrite(this, org.json.JSONObject()
                .put("id", healthyWire.ref.id)
                .put("name", healthyWire.ref.name)
                .put("descriptor", Base64.getEncoder().encodeToString(healthyWire.descriptorBytes))
                .put("terminal", false).toString().encodeToByteArray())
            setLastModified(now - 31 * day)
        }
        java.nio.file.Files.createSymbolicLink(
            java.io.File(accountDirectory, "completed").toPath(), targetDirectory.toPath(),
        )
        var classifyCalls = 0
        val receiver = DriveLateMediaReceiver(temporary.root, account, get = {
            error("completed audit must not download")
        }, active = {}, classify = {
            classifyCalls++
            LateMediaDisposition.Present
        }, restore = { _, _ -> error("must not restore") }, now = { now })

        assertEquals(0, receiver.auditCompleted("").failures)
        assertEquals(0, classifyCalls)
        assertTrue(receipt.exists())
    }

    @Test fun completedReceiptsCompressOnlyWhenSmallerAndRemainAuditable() = runBlocking {
        val wire = wire("a", image())
        var present = true
        var descriptorRequests = 0
        val receiver = DriveLateMediaReceiver(temporary.root, "a", get = {
            descriptorRequests++
            assertEquals(wire.ref.id, it)
            wire.descriptorBytes
        }, active = {}, classify = {
            if (present) LateMediaDisposition.Present else LateMediaDisposition.Stale
        }, restore = { _, _ -> error("must not restore a present image") })

        receiver.record(wire.ref)
        assertEquals(0, receiver.replay("").failures)
        val directory = java.io.File(temporary.root, DriveV2Codec.hash("a".encodeToByteArray()))
        val receipt = java.io.File(java.io.File(directory, "completed"),
            DriveV2Codec.hash(wire.ref.id.encodeToByteArray()))
        val stored = receipt.readBytes()
        val expected = org.json.JSONObject().put("id", wire.ref.id).put("name", wire.ref.name)
            .put("descriptor", Base64.getEncoder().encodeToString(wire.descriptorBytes))
            .put("terminal", false).toString().encodeToByteArray()
        val compressedSize = ByteArrayOutputStream().use { output ->
            GZIPOutputStream(output).use { it.write(expected) }
            output.size()
        }
        val compressed = stored.size >= 2 && stored[0] == 0x1f.toByte() && stored[1] == 0x8b.toByte()
        assertEquals(compressedSize < expected.size, compressed)
        val expanded = if (compressed) GZIPInputStream(ByteArrayInputStream(stored)).use { it.readBytes() } else stored
        assertEquals(expected.decodeToString(), expanded.decodeToString())

        present = false
        assertEquals(0, receiver.auditCompleted("").failures)
        assertEquals(0L, receipt.length())
        assertEquals(1, descriptorRequests)
    }

    @Test fun compressedReceiptExpansionIsBoundedAndTheReceiptIsPreservedOnFailure() = runBlocking {
        val wire = wire("a", image())
        val directory = java.io.File(temporary.root, DriveV2Codec.hash("a".encodeToByteArray()))
        val receipt = java.io.File(java.io.File(directory, "completed"),
            DriveV2Codec.hash(wire.ref.id.encodeToByteArray()))
        val oversized = org.json.JSONObject().put("id", wire.ref.id).put("name", wire.ref.name)
            .put("padding", "x".repeat(256 * 1024)).toString().encodeToByteArray()
        val compressed = ByteArrayOutputStream().use { output ->
            GZIPOutputStream(output).use { it.write(oversized) }
            output.toByteArray()
        }
        DriveV2Codec.atomicWrite(receipt, compressed)
        val receiver = DriveLateMediaReceiver(temporary.root, "a", get = { error("must not fetch") },
            active = {}, classify = { error("must not classify") }, restore = { _, _ -> error("must not restore") })

        val result = receiver.auditCompleted("")
        assertEquals(1, result.failures)
        assertTrue(receipt.isFile)
        assertTrue(receipt.length() > 0)
    }

}
