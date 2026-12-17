package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.graphics.Bitmap
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DriveLateMediaPublisherTest {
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

    private class MemoryDrive : DriveSyncTransport {
        val objects = linkedMapOf<String, Pair<String, ByteArray>>()
        val mimeTypes = linkedMapOf<String, String>()
        var generated = 0
        var failAfterDescriptor = false
        var missingCreateId: String? = null
        var afterPack: () -> Unit = {}
        var afterGenerate: (String) -> Unit = {}
        override suspend fun generateId(): String {
            val id = "reserved-${++generated}"
            afterGenerate(id)
            return id
        }
        override suspend fun create(id: String, name: String, mime: String, bytes: ByteArray) {
            if (id == missingCreateId) throw DriveApiException(404, "reserved object unavailable")
            if (id in objects) throw DriveApiException(409, "exists")
            objects[id] = name to bytes.copyOf()
            mimeTypes[id] = mime
            if (name.startsWith("folio-v2-pack-")) afterPack()
            if (name.startsWith(DriveLateMedia.PREFIX) && failAfterDescriptor) {
                failAfterDescriptor = false
                throw DriveApiException(503, "response lost")
            }
        }
        override suspend fun get(id: String): ByteArray = requireNotNull(objects[id]).second.copyOf()
        override suspend fun findFile(name: String): DriveFileRef? =
            objects.entries.firstOrNull { it.value.first == name }?.let {
                DriveFileRef(it.key, it.value.first, mimeTypes[it.key])
            }
        override suspend fun startCursor() = error("unused")
        override suspend fun listFiles(page: String?) = error("unused")
        override suspend fun changes(cursor: String) = error("unused")
    }

    @Test fun responseLostAfterPublicationResumesSameObjectsAndPersistsReceipt() = runBlocking {
        val drive = MemoryDrive()
        val image = image()
        val entry = lateMediaEntry("account-a", "article", 1L, "body", image)
        fun publisher() = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { true }, { image })
        drive.failAfterDescriptor = true
        assertTrue(runCatching { publisher().publish(entry) }.exceptionOrNull() is DriveApiException)
        assertEquals(entry, publisher().pendingEntry())
        assertEquals(2, drive.generated)
        assertEquals(2, drive.objects.size)
        assertEquals(LateMediaPublishResult.Published, publisher().publish(entry))
        assertNull(publisher().pendingEntry())
        assertEquals(LateMediaPublishResult.AlreadyPublished, publisher().publish(entry))
        assertEquals(2, drive.generated)
        assertEquals(2, drive.objects.size)
        val wire = drive.objects.values.single { it.first.startsWith(DriveLateMedia.PREFIX) }
        val descriptor = DriveLateMedia.decode(wire.first, wire.second)
        assertArrayEquals(image.bytes, descriptor.verifyImage(drive.get(descriptor.packId)))
    }

    @Test fun conflictingReservedPackIdIsReplacedWithoutOverwritingRemoteObject() = runBlocking {
        val drive = MemoryDrive()
        val foreign = byteArrayOf(9, 8, 7)
        drive.objects["reserved-1"] = "foreign-object" to foreign
        val image = image()
        val entry = lateMediaEntry("account-a", "article", 1L, "body", image)
        val publisher = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { true }, { image })

        assertEquals(LateMediaPublishResult.Published, publisher.publish(entry))
        assertArrayEquals(foreign, drive.get("reserved-1"))
        val pack = drive.objects.entries.single { it.value.first.startsWith("folio-v2-pack-") }
        assertNotEquals("reserved-1", pack.key)
        val descriptorWire = drive.objects.values.single { it.first.startsWith(DriveLateMedia.PREFIX) }
        val descriptor = DriveLateMedia.decode(descriptorWire.first, descriptorWire.second)
        assertEquals(pack.key, descriptor.packId)
        assertEquals(4, drive.generated)
        assertTrue(File(File(File(temporary.root, DriveV2Codec.hash("account-a".encodeToByteArray())), "receipts"), entry.id).isFile)
    }

    @Test fun conflictingReservedDescriptorIdIsReplacedWithoutOverwritingRemoteObject() = runBlocking {
        val drive = MemoryDrive()
        val foreign = byteArrayOf(4, 5, 6)
        drive.objects["reserved-2"] = "foreign-object" to foreign
        val image = image()
        val entry = lateMediaEntry("account-a", "article", 1L, "body", image)
        val publisher = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { true }, { image })

        assertEquals(LateMediaPublishResult.Published, publisher.publish(entry))
        assertArrayEquals(foreign, drive.get("reserved-2"))
        assertTrue(drive.objects.containsKey("reserved-1"))
        val descriptorEntry = drive.objects.entries.single { it.value.first.startsWith(DriveLateMedia.PREFIX) }
        assertNotEquals("reserved-2", descriptorEntry.key)
        val descriptor = DriveLateMedia.decode(descriptorEntry.value.first, descriptorEntry.value.second)
        assertEquals("reserved-1", descriptor.packId)
        assertEquals(3, drive.generated)
    }

    @Test fun reservedPackIdWithSameBytesButWrongNameIsRotated() = runBlocking {
        val drive = MemoryDrive()
        val image = image()
        val pack = DriveV2Codec.mediaPack(listOf(image))
        drive.afterGenerate = { id ->
            if (id == "reserved-1") {
                drive.objects[id] = "foreign-object" to pack.copyOf()
                drive.mimeTypes[id] = "application/zip"
            }
        }
        val entry = lateMediaEntry("account-a", "article", 1L, "body", image)
        val publisher = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { true }, { image })

        assertEquals(LateMediaPublishResult.Published, publisher.publish(entry))
        assertEquals("foreign-object", drive.objects.getValue("reserved-1").first)
        assertArrayEquals(pack, drive.get("reserved-1"))
        val descriptorWire = drive.objects.entries.single { it.value.first.startsWith(DriveLateMedia.PREFIX) }
        val descriptor = DriveLateMedia.decode(descriptorWire.value.first, descriptorWire.value.second)
        assertNotEquals("reserved-1", descriptor.packId)
        assertEquals("application/zip", drive.mimeTypes[descriptor.packId])
    }

    @Test fun reservedPackIdWithSameNameAndBytesButWrongMimeIsRotated() = runBlocking {
        val drive = MemoryDrive()
        val image = image()
        val pack = DriveV2Codec.mediaPack(listOf(image))
        val packName = "folio-v2-pack-${DriveV2Codec.hash(pack)}"
        drive.afterGenerate = { id ->
            if (id == "reserved-1") {
                drive.objects[id] = packName to pack.copyOf()
                drive.mimeTypes[id] = "text/plain"
            }
        }
        val entry = lateMediaEntry("account-a", "article", 1L, "body", image)
        val publisher = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { true }, { image })

        assertEquals(LateMediaPublishResult.Published, publisher.publish(entry))
        assertEquals(packName, drive.objects.getValue("reserved-1").first)
        assertEquals("text/plain", drive.mimeTypes["reserved-1"])
        assertArrayEquals(pack, drive.get("reserved-1"))
        val descriptorWire = drive.objects.entries.single { it.value.first.startsWith(DriveLateMedia.PREFIX) }
        val descriptor = DriveLateMedia.decode(descriptorWire.value.first, descriptorWire.value.second)
        assertNotEquals("reserved-1", descriptor.packId)
        assertEquals("application/zip", drive.mimeTypes[descriptor.packId])
    }

    @Test fun reservedDescriptorIdWithSameBytesButWrongNameIsRotated() = runBlocking {
        val drive = MemoryDrive()
        val image = image()
        val entry = lateMediaEntry("account-a", "article", 1L, "body", image)
        val pack = DriveV2Codec.mediaPack(listOf(image))
        val descriptorBytes = DriveLateMedia(
            entry.articleId, entry.bodyRevision, entry.bodyOperationId, entry.reference, entry.mime,
            entry.imageHash, "reserved-1", DriveV2Codec.hash(pack),
        ).encode()
        val descriptorName = DriveLateMedia.PREFIX + DriveV2Codec.hash(descriptorBytes)
        drive.afterGenerate = { id ->
            if (id == "reserved-2") {
                drive.objects[id] = "foreign-object" to descriptorBytes.copyOf()
                drive.mimeTypes[id] = "application/gzip"
            }
        }
        val publisher = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { true }, { image })

        assertEquals(LateMediaPublishResult.Published, publisher.publish(entry))
        assertEquals("foreign-object", drive.objects.getValue("reserved-2").first)
        assertArrayEquals(descriptorBytes, drive.get("reserved-2"))
        val descriptorWire = drive.objects.entries.single { it.value.first == descriptorName }
        assertNotEquals("reserved-2", descriptorWire.key)
        assertEquals("application/gzip", drive.mimeTypes[descriptorWire.key])
        assertEquals(descriptorBytes.toList(), descriptorWire.value.second.toList())
    }

    @Test fun repeatedReplacementPackConflictDefersWithRewrittenStageAndResumesSameIds() = runBlocking {
        val drive = MemoryDrive()
        val originalForeign = byteArrayOf(1, 2, 3)
        val replacementForeign = byteArrayOf(4, 5, 6)
        drive.objects["reserved-1"] = "original-foreign" to originalForeign
        drive.objects["reserved-3"] = "replacement-foreign" to replacementForeign
        val image = image()
        val entry = lateMediaEntry("account-a", "article", 1L, "body", image)
        var clock = 100_000L
        fun publisher() = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { true }, { image }, now = { clock })

        assertEquals(LateMediaPublishResult.Deferred, publisher().publish(entry))
        assertNull(publisher().pendingEntry())
        assertArrayEquals(originalForeign, drive.get("reserved-1"))
        assertArrayEquals(replacementForeign, drive.get("reserved-3"))
        assertEquals(4, drive.generated)

        clock += DriveLateMediaPublisher.RETRY_DELAY
        drive.objects.remove("reserved-3")
        assertEquals(LateMediaPublishResult.Published, publisher().publish(entry))
        assertEquals(4, drive.generated)
        assertArrayEquals(originalForeign, drive.get("reserved-1"))
        val pack = drive.objects.entries.single { it.value.first.startsWith("folio-v2-pack-") }
        assertEquals("reserved-3", pack.key)
        val descriptorWire = drive.objects.values.single { it.first.startsWith(DriveLateMedia.PREFIX) }
        val descriptor = DriveLateMedia.decode(descriptorWire.first, descriptorWire.second)
        assertEquals("reserved-3", descriptor.packId)
    }

    @Test fun bodyChangeDuringPackUploadDoesNotPublishDescriptor() = runBlocking {
        val drive = MemoryDrive()
        val image = image()
        val entry = lateMediaEntry("account-a", "article", 1L, "body", image)
        var current = true
        drive.afterPack = { current = false }
        val publisher = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { current }, { image })
        assertEquals(LateMediaPublishResult.Stale, publisher.publish(entry))
        assertNull(publisher.pendingEntry())
        assertEquals(1, drive.objects.size)
        assertTrue(drive.objects.values.single().first.startsWith("folio-v2-pack-"))
    }

    @Test fun samePackReusedAcrossReferencesAndReceiptsAreAccountScoped() = runBlocking {
        val drive = MemoryDrive()
        val image = image()
        val a = lateMediaEntry("account-a", "article", 1L, "body", image)
        val other = image.copy(originalRef = "https://example.com/other.png")
        val b = lateMediaEntry("account-a", "article", 1L, "body", other)
        val publisher = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { true },
            { if (it == a) image else other })
        assertEquals(LateMediaPublishResult.Published, publisher.publish(a))
        assertEquals(LateMediaPublishResult.Published, publisher.publish(b))
        assertEquals(3, drive.objects.size)
        assertEquals(3, drive.generated)
        val differentAccount = DriveLateMediaPublisher(temporary.root, "account-b", drive, {}, { true }, { image })
        assertTrue(runCatching { differentAccount.publish(a) }.isFailure)
        assertNull(differentAccount.pendingEntry())
    }

    @Test fun deferredStageDoesNotBlockOtherImagesAndResumesWithSameIds() = runBlocking {
        val drive = MemoryDrive()
        val image = image()
        val other = image.copy(originalRef = "https://example.com/other.png")
        val a = lateMediaEntry("account-a", "article", 1L, "body", image)
        val b = lateMediaEntry("account-a", "article", 1L, "body", other)
        var clock = 100000L
        fun publisher() = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { true },
            { if (it == a) image else other }, now = { clock })
        drive.missingCreateId = "reserved-2"
        assertEquals(LateMediaPublishResult.Deferred, publisher().publish(a))
        assertNull(publisher().pendingEntry())
        assertEquals(2, drive.generated)
        assertEquals(1, drive.objects.size)
        assertEquals(LateMediaPublishResult.Published, publisher().publish(b))
        assertEquals(3, drive.generated)
        assertEquals(2, drive.objects.size)
        drive.missingCreateId = null
        assertEquals(LateMediaPublishResult.Deferred, publisher().publish(a))
        assertEquals(2, drive.objects.size)
        clock += DriveLateMediaPublisher.RETRY_DELAY
        assertEquals(LateMediaPublishResult.Published, publisher().publish(a))
        assertTrue(drive.objects.containsKey("reserved-2"))
        assertEquals(3, drive.generated)
        assertEquals(3, drive.objects.size)
        assertEquals(LateMediaPublishResult.AlreadyPublished, publisher().publish(a))
    }

    @Test fun supersededDeferredStageIsRemovedWithoutPublishing() = runBlocking {
        val drive = MemoryDrive()
        val image = image()
        val a = lateMediaEntry("account-a", "article", 1L, "body", image)
        var current = true
        fun publisher() = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { current }, { image })
        drive.missingCreateId = "reserved-2"
        assertEquals(LateMediaPublishResult.Deferred, publisher().publish(a))
        current = false
        publisher().maintainDeferred()
        assertEquals(LateMediaPublishResult.Stale, publisher().publish(a))
        assertNull(publisher().pendingEntry())
        assertEquals(1, drive.objects.size)
        val dir = java.io.File(temporary.root, DriveV2Codec.hash("account-a".encodeToByteArray()))
        assertTrue(java.io.File(dir, "deferred").listFiles().orEmpty().isEmpty())
    }


    private fun markerId(index: Int) = index.toString(16).padStart(64, '0')

    @Test fun expiredOrphanRetryMarkersAreRemovedInBoundedResumablePages() = runBlocking {
        val clock = 100_000L
        fun publisher() = DriveLateMediaPublisher(temporary.root, "account-a", MemoryDrive(), {}, { true }, { null }, now = { clock })
        val accountDirectory = File(temporary.root, DriveV2Codec.hash("account-a".encodeToByteArray()))
        val deferred = File(accountDirectory, "deferred").apply { mkdirs() }
        val names = (0 until 40).map { markerId(it) + ".retry" }
        names.asReversed().forEach { File(deferred, it).writeText((clock - 1).toString()) }

        publisher().maintainDeferred()
        assertEquals(8, names.count { File(deferred, it).exists() })
        val cursor = File(accountDirectory, "retry-cleanup.cursor")
        assertTrue(cursor.isFile)
        assertEquals(names[31], cursor.readText())

        publisher().maintainDeferred()
        assertTrue(names.none { File(deferred, it).exists() })
        assertFalse(cursor.exists())
    }

    @Test fun futureAndLiveRetryMarkersArePreservedIncludingActivePendingStage() = runBlocking {
        val clock = 100_000L
        val drive = MemoryDrive()
        val image = image()
        val entry = lateMediaEntry("account-a", "article", 1L, "body", image)
        drive.missingCreateId = "reserved-2"
        val publisher = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { true }, { image }, now = { clock })
        assertEquals(LateMediaPublishResult.Deferred, publisher.publish(entry))

        val accountDirectory = File(temporary.root, DriveV2Codec.hash("account-a".encodeToByteArray()))
        val deferred = File(accountDirectory, "deferred")
        val liveMarker = File(deferred, entry.id + ".retry")
        val futureMarker = File(deferred, markerId(200) + ".retry")
        futureMarker.writeText((clock + DriveLateMediaPublisher.RETRY_DELAY).toString())
        val implausibleMarker = File(deferred, markerId(201) + ".retry")
        implausibleMarker.writeText((clock + DriveLateMediaPublisher.RETRY_DELAY * 2).toString())
        val malformedMarker = File(deferred, markerId(202) + ".retry")
        malformedMarker.writeText("not-a-timestamp")
        publisher.maintainDeferred()
        assertTrue(liveMarker.isFile)
        assertTrue(futureMarker.isFile)
        assertFalse(implausibleMarker.exists())
        assertFalse(malformedMarker.exists())

        Files.move(
            File(deferred, entry.id + ".json").toPath(),
            File(accountDirectory, "pending.json").toPath(),
            StandardCopyOption.ATOMIC_MOVE,
        )
        publisher.maintainDeferred()
        assertTrue(liveMarker.isFile)
        assertTrue(futureMarker.isFile)
    }

    @Test fun unreadablePendingStageDisablesOrphanMarkerPruning() = runBlocking {
        val clock = 100_000L
        val publisher = DriveLateMediaPublisher(temporary.root, "account-a", MemoryDrive(), {}, { true }, { null }, now = { clock })
        val accountDirectory = File(temporary.root, DriveV2Codec.hash("account-a".encodeToByteArray()))
        val deferred = File(accountDirectory, "deferred").apply { mkdirs() }
        File(accountDirectory, "pending.json").writeText("corrupt stage")
        val marker = File(deferred, markerId(1) + ".retry").apply { writeText((clock - 1).toString()) }

        publisher.maintainDeferred()
        assertTrue(marker.isFile)
    }


    @Test fun corruptPendingStageIsQuarantinedAndOutboxCanBeRestaged() = runBlocking {
        val drive = MemoryDrive()
        val image = image()
        val entry = lateMediaEntry("account-a", "article", 1L, "body", image)
        val publisher = DriveLateMediaPublisher(temporary.root, "account-a", drive, {}, { true }, { image })
        val accountDirectory = File(temporary.root, DriveV2Codec.hash("account-a".encodeToByteArray()))
        accountDirectory.mkdirs()
        val pending = File(accountDirectory, "pending.json").apply { writeText("{broken stage") }

        assertNull(publisher.pendingEntry())
        assertFalse(pending.exists())
        val quarantine = File(accountDirectory, "quarantine")
        val preserved = quarantine.listFiles().orEmpty().single { it.name.endsWith(".stage-corrupt") }
        assertEquals("{broken stage", preserved.readText())

        assertEquals(LateMediaPublishResult.Published, publisher.publish(entry))
        assertTrue(File(accountDirectory, "receipts/${entry.id}").isFile)
    }

    @Test fun corruptDeferredStageAndRetryMarkerMoveToQuarantineWithoutDataLoss() = runBlocking {
        val publisher = DriveLateMediaPublisher(temporary.root, "account-a", MemoryDrive(), {}, { true }, { null })
        val accountDirectory = File(temporary.root, DriveV2Codec.hash("account-a".encodeToByteArray()))
        val deferred = File(accountDirectory, "deferred").apply { mkdirs() }
        val id = markerId(777)
        val stage = File(deferred, "${id}.json").apply { writeText("not valid stage JSON") }
        val retry = File(deferred, "${id}.retry").apply { writeText("12345") }

        publisher.maintainDeferred()

        assertFalse(stage.exists())
        assertFalse(retry.exists())
        val quarantined = File(accountDirectory, "quarantine").listFiles().orEmpty()
        val preservedStage = quarantined.single { it.name.endsWith(".stage-corrupt") }
        val preservedRetry = quarantined.single { it.name.endsWith(".retry-corrupt") }
        assertEquals("not valid stage JSON", preservedStage.readText())
        assertEquals("12345", preservedRetry.readText())
    }

    @Test fun fullQuarantineFailsClosedAndLeavesCorruptPendingBytesInPlace() = runBlocking {
        val publisher = DriveLateMediaPublisher(temporary.root, "account-a", MemoryDrive(), {}, { true }, { null })
        val accountDirectory = File(temporary.root, DriveV2Codec.hash("account-a".encodeToByteArray()))
        val quarantine = File(accountDirectory, "quarantine").apply { mkdirs() }
        repeat(8) { File(quarantine, "saved-$it.stage-corrupt").writeText("preserved") }
        val pending = File(accountDirectory, "pending.json").apply { writeText("{broken stage") }

        val failure = runCatching { publisher.pendingEntry() }.exceptionOrNull()
        assertTrue(failure is IllegalStateException)
        assertTrue(pending.isFile)
        assertEquals(8, quarantine.listFiles().orEmpty().count { it.name.endsWith(".stage-corrupt") })
    }

}
