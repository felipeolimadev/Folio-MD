package com.felipeserver.nous_readitlater.sync

import java.io.File
import java.util.Base64
import org.json.JSONObject

internal enum class LateMediaPublishResult { Published, AlreadyPublished, Stale, Missing }

/**
 * One account-scoped, immutable outgoing stage. No network publication precedes
 * the durable stage. Caller serializes sessions as in DriveSyncWorker.
 * Not yet wired into the live engine: incoming replay must land first.
 */
internal class DriveLateMediaPublisher(
    root: File,
    private val accountId: String,
    private val drive: DriveSyncTransport,
    private val active: suspend () -> Unit,
    private val isCurrent: suspend (LateMediaOutboxEntry) -> Boolean,
    private val loadImage: suspend (LateMediaOutboxEntry) -> SyncLocalImage?,
) {
    private val directory = File(root, DriveV2Codec.hash(accountId.encodeToByteArray()))
    private val pending = File(directory, "pending.json")
    private val receipts = File(directory, "receipts")

    private data class Stage(
        val entry: LateMediaOutboxEntry,
        val descriptorId: String,
        val descriptor: DriveLateMedia,
        val descriptorBytes: ByteArray,
        val pack: ByteArray,
        val reusedPack: Boolean,
    )

    private fun receipt(entry: LateMediaOutboxEntry): File {
        require(entry.id.matches(Regex("[0-9a-f]{64}")) && entry.accountId == accountId)
        return File(receipts, entry.id)
    }

    private fun readStage(): Stage? {
        if (!pending.isFile) return null
        val raw = pending.inputStream().use { DriveV2Codec.readBounded(it, MAX_STAGE) }
        val doc = JSONObject(raw.decodeToString())
        require(doc.getString("account") == accountId)
        val descriptorId = doc.getString("descriptorId")
        require(DriveV2Codec.validId(descriptorId))
        val descriptorBytes = Base64.getDecoder().decode(doc.getString("descriptor"))
        val descriptor = DriveLateMedia.decode(DriveLateMedia.PREFIX + DriveV2Codec.hash(descriptorBytes), descriptorBytes)
        val pack = Base64.getDecoder().decode(doc.getString("pack"))
        val image = SyncLocalImage(descriptor.reference, descriptor.mime, descriptor.verifyImage(pack))
        val entry = lateMediaEntry(accountId, descriptor.articleId, descriptor.bodyRevision, descriptor.bodyOperationId, image)
        require(entry.id == doc.getString("entryId"))
        return Stage(entry, descriptorId, descriptor, descriptorBytes, pack, doc.getBoolean("reusedPack"))
    }

    /** Resume this item before selecting another outbox row. */
    fun pendingEntry(): LateMediaOutboxEntry? = readStage()?.entry

    private suspend fun stage(entry: LateMediaOutboxEntry): Stage? {
        active()
        val image = loadImage(entry) ?: return null
        require(image.bytes.size in 1..OfflineImagePolicy.MAX_IMAGE_BYTES)
        require(OfflineImagePolicy.rasterMime(image.bytes) == image.mimeType)
        if (lateMediaEntry(accountId, entry.articleId, entry.bodyRevision, entry.bodyOperationId, image) != entry) return null
        val pack = DriveV2Codec.mediaPack(listOf(image))
        val hash = DriveV2Codec.hash(pack)
        active()
        val existing = drive.findFile(PACK_PREFIX + hash)
        val packId = if (existing != null) {
            active()
            require(drive.get(existing.id).contentEquals(pack)) { "Existing media pack checksum mismatch" }
            existing.id
        } else {
            active()
            drive.generateId()
        }
        val descriptor = DriveLateMedia(entry.articleId, entry.bodyRevision, entry.bodyOperationId,
            entry.reference, entry.mime, entry.imageHash, packId, hash)
        val bytes = descriptor.encode()
        val name = DriveLateMedia.PREFIX + DriveV2Codec.hash(bytes)
        active()
        val previous = drive.findFile(name)
        val descriptorId = if (previous != null) {
            active()
            require(drive.get(previous.id).contentEquals(bytes)) { "Existing media descriptor checksum mismatch" }
            previous.id
        } else {
            active()
            drive.generateId()
        }
        require(DriveV2Codec.validId(descriptorId))
        active()
        if (!isCurrent(entry)) return null
        val raw = JSONObject().put("account", accountId).put("entryId", entry.id)
            .put("descriptorId", descriptorId).put("reusedPack", existing != null)
            .put("descriptor", Base64.getEncoder().encodeToString(bytes))
            .put("pack", Base64.getEncoder().encodeToString(pack)).toString().encodeToByteArray()
        require(raw.size <= MAX_STAGE)
        DriveV2Codec.atomicWrite(pending, raw)
        return Stage(entry, descriptorId, descriptor, bytes, pack, existing != null)
    }

    suspend fun publish(entry: LateMediaOutboxEntry): LateMediaPublishResult {
        active()
        val receipt = receipt(entry)
        val saved = readStage()
        require(saved == null || saved.entry == entry) { "Resume pending media before selecting another item" }
        if (receipt.isFile && receipt.readText() == entry.id) {
            if (saved != null) check(pending.delete())
            return LateMediaPublishResult.AlreadyPublished
        }
        if (!isCurrent(entry)) {
            if (saved != null) check(pending.delete())
            return LateMediaPublishResult.Stale
        }
        val staged = saved ?: stage(entry) ?: return LateMediaPublishResult.Missing
        active()
        if (!isCurrent(entry)) {
            check(pending.delete())
            return LateMediaPublishResult.Stale
        }
        val descriptor = staged.descriptor
        if (staged.reusedPack) {
            require(drive.get(descriptor.packId).contentEquals(staged.pack))
        } else {
            createOrVerify(drive, descriptor.packId, PACK_PREFIX + descriptor.packHash, "application/zip", staged.pack)
        }
        active()
        // A body change during the pack upload must not publish a stale descriptor.
        if (!isCurrent(entry)) {
            check(pending.delete())
            return LateMediaPublishResult.Stale
        }
        createOrVerify(drive, staged.descriptorId, DriveLateMedia.PREFIX + DriveV2Codec.hash(staged.descriptorBytes),
            "application/gzip", staged.descriptorBytes)
        active()
        // Receipt first: a crash before stage removal is safe to replay.
        DriveV2Codec.atomicWrite(receipt, entry.id.encodeToByteArray())
        check(pending.delete())
        return LateMediaPublishResult.Published
    }

    companion object {
        private const val MAX_STAGE = 8 * 1024 * 1024
        private const val PACK_PREFIX = "folio-v2-pack-"
    }
}
