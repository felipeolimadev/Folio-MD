package com.felipeserver.nous_readitlater.sync

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Base64
import java.util.UUID
import org.json.JSONObject

internal enum class LateMediaPublishResult { Published, AlreadyPublished, Stale, Missing, Deferred }

/**
 * One account-scoped, immutable outgoing stage. No network publication precedes
 * the durable stage. Caller serializes sessions as in DriveSyncWorker.
 * Remote conflicts are deferred independently; transient errors retain the active stage.
 */
internal class DriveLateMediaPublisher(
    root: File,
    private val accountId: String,
    private val drive: DriveSyncTransport,
    private val active: suspend () -> Unit,
    private val isCurrent: suspend (LateMediaOutboxEntry) -> Boolean,
    private val loadImage: suspend (LateMediaOutboxEntry) -> SyncLocalImage?,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val directory = File(root, DriveV2Codec.hash(accountId.encodeToByteArray()))
    private val pending = File(directory, "pending.json")
    private val receipts = File(directory, "receipts")
    private val deferred = File(directory, "deferred")
    private val retryCleanupCursor = File(directory, "retry-cleanup.cursor")
    private val quarantine = File(directory, "quarantine")
    private class RemoteMismatch : Exception("Remote media checksum mismatch")

    private class InvalidStageException(cause: Exception) : Exception("Stored late-media stage is invalid", cause)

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

    private fun readStage(file: File = pending): Stage? {
        if (!file.isFile) return null
        val raw = try {
            file.inputStream().use { DriveV2Codec.readBounded(it, MAX_STAGE) }
        } catch (io: IOException) {
            throw io
        } catch (invalid: Exception) {
            throw InvalidStageException(invalid)
        }
        return try {
            val doc = JSONObject(raw.decodeToString())
            require(doc.getString("account") == accountId)
            val descriptorId = doc.getString("descriptorId")
            require(DriveV2Codec.validId(descriptorId))
            val descriptorBytes = Base64.getDecoder().decode(doc.getString("descriptor"))
            val descriptor = DriveLateMedia.decode(
                DriveLateMedia.PREFIX + DriveV2Codec.hash(descriptorBytes), descriptorBytes,
            )
            val pack = Base64.getDecoder().decode(doc.getString("pack"))
            val image = SyncLocalImage(descriptor.reference, descriptor.mime, descriptor.verifyImage(pack))
            val entry = lateMediaEntry(
                accountId, descriptor.articleId, descriptor.bodyRevision, descriptor.bodyOperationId, image,
            )
            require(entry.id == doc.getString("entryId"))
            Stage(entry, descriptorId, descriptor, descriptorBytes, pack, doc.getBoolean("reusedPack"))
        } catch (invalid: Exception) {
            throw InvalidStageException(invalid)
        }
    }

    /** Preserve corrupt bytes for diagnosis; never discard a stage to unblock sync. */
    private fun quarantineStage(file: File) {
        if (!file.isFile) return
        val existing = BoundedDirectoryPage.oldest(quarantine, MAX_QUARANTINED_STAGES) {
            it.endsWith(".stage-corrupt")
        }?.files.orEmpty()
        check(existing.size < MAX_QUARANTINED_STAGES) {
            "A quarentena de mídia está cheia; o stage original foi preservado."
        }
        if (!quarantine.exists() && !quarantine.mkdirs()) {
            throw IOException("Não foi possível criar a quarentena de mídia.")
        }
        val suffix = UUID.randomUUID().toString()
        val target = File(quarantine, "${file.name}.$suffix.stage-corrupt")
        Files.move(file.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
        if (file.parentFile == deferred && file.name.endsWith(".json")) {
            val entryId = file.name.removeSuffix(".json")
            val retry = File(deferred, "$entryId.retry")
            if (retry.isFile) {
                val retryTarget = File(quarantine, "$entryId.$suffix.retry-corrupt")
                Files.move(retry.toPath(), retryTarget.toPath(), StandardCopyOption.ATOMIC_MOVE)
            }
        }
    }

    /** Resume this item before selecting another outbox row. */
    fun pendingEntry(): LateMediaOutboxEntry? = try {
        readStage()?.entry
    } catch (_: InvalidStageException) {
        quarantineStage(pending)
        null
    }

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
            if (!drive.get(existing.id).contentEquals(pack)) throw RemoteMismatch()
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
            if (!drive.get(previous.id).contentEquals(bytes)) throw RemoteMismatch()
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

    private fun parked(entry: LateMediaOutboxEntry): File {
        receipt(entry) // validate account and deterministic filename
        return File(deferred, entry.id + ".json")
    }

    private fun retryFile(entry: LateMediaOutboxEntry): File {
        receipt(entry)
        return File(deferred, entry.id + ".retry")
    }

    private fun parkedFiles(): List<File> = BoundedDirectoryPage.oldest(deferred, MAX_PARKED) {
        it.matches(PARKED_NAME)
    }?.files.orEmpty()

    /** Reclaim only stages whose exact body is no longer current. */
    suspend fun maintainDeferred() {
        for (file in parkedFiles().take(MAX_PARKED)) {
            active()
            val staged = try {
                readStage(file)
            } catch (_: InvalidStageException) {
                quarantineStage(file)
                continue
            } ?: continue
            if (!isCurrent(staged.entry)) {
                check(file.delete())
                val retry = retryFile(staged.entry)
                if (retry.exists()) check(retry.delete())
            }
        }
        maintainOrphanRetryMarkers()
    }

    /**
     * Retry markers are retained while their payload is parked or pending.
     * Once an orphaned marker's backoff expires, reclaim it in bounded pages.
     * A corrupt pending stage disables pruning for this pass.
     */
    private suspend fun maintainOrphanRetryMarkers() {
        active()
        val pendingId = if (pending.isFile) {
            val stage = try {
                readStage()
            } catch (_: Exception) {
                return
            } ?: return
            stage.entry.id
        } else null

        val cursor = if (retryCleanupCursor.isFile) {
            runCatching {
                retryCleanupCursor.inputStream().use { DriveV2Codec.readBounded(it, 128) }
                    .decodeToString().takeIf { it.matches(RETRY_NAME) }
            }.getOrNull().orEmpty()
        } else ""
        val page = BoundedDirectoryPage.after(deferred, cursor, MAX_RETRY_MARKERS_PER_SWEEP) {
            it.matches(RETRY_NAME)
        } ?: return

        for (file in page.files) {
            active()
            val entryId = file.name.removeSuffix(".retry")
            if (entryId == pendingId || File(deferred, "$entryId.json").isFile) continue
            val retryValue = try {
                file.inputStream().use { DriveV2Codec.readBounded(it, 64) }.decodeToString().trim()
            } catch (_: Exception) {
                continue
            }
            val retryAt = retryValue.toLongOrNull()
            val clock = now()
            // Match publish(): an expired, malformed or implausibly-future marker
            // no longer represents an active backoff and may be reclaimed.
            if (retryAt == null || retryAt <= clock || retryAt > clock + RETRY_DELAY) file.delete()
        }

        if (page.hasMore && page.files.isNotEmpty()) {
            runCatching {
                DriveV2Codec.atomicWrite(retryCleanupCursor, page.files.last().name.encodeToByteArray())
            }
        } else if (retryCleanupCursor.exists()) {
            retryCleanupCursor.delete()
        }
    }

    private fun parkActive(entry: LateMediaOutboxEntry) {
        val saved = readStage() ?: return
        require(saved.entry == entry)
        val target = parked(entry)
        check(!target.exists())
        target.parentFile?.mkdirs()
        Files.move(pending.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }

    private fun defer(entry: LateMediaOutboxEntry): LateMediaPublishResult {
        DriveV2Codec.atomicWrite(retryFile(entry), (now() + RETRY_DELAY).toString().encodeToByteArray())
        parkActive(entry)
        return LateMediaPublishResult.Deferred
    }

    suspend fun publish(entry: LateMediaOutboxEntry): LateMediaPublishResult {
        active()
        val parked = parked(entry)
        val retry = retryFile(entry)
        val saved = try {
            readStage()
        } catch (_: InvalidStageException) {
            quarantineStage(pending)
            null
        }
        require(saved == null || saved.entry == entry) { "Resume pending media before selecting another item" }
        if (!isCurrent(entry)) {
            if (saved != null) check(pending.delete())
            if (parked.exists()) check(parked.delete())
            if (retry.exists()) check(retry.delete())
            return LateMediaPublishResult.Stale
        }
        val clock = now()
        val retryAfter = if (retry.isFile) retry.readText().toLongOrNull() ?: 0L else 0L
        if (retryAfter in (clock + 1)..(clock + RETRY_DELAY)) {
            if (saved != null) parkActive(entry) // recover interruption before rename
            return LateMediaPublishResult.Deferred
        }
        if (parked.isFile) {
            check(saved == null)
            Files.move(parked.toPath(), pending.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } else if (saved == null && parkedFiles().size >= MAX_PARKED && !receipt(entry).isFile) {
            // Bound retained payloads. Existing deferred items can still resume.
            return LateMediaPublishResult.Deferred
        }
        val result = try {
            publishActive(entry)
        } catch (auth: DriveAuthorizationException) {
            throw auth
        } catch (remote: DriveApiException) {
            if (remote.statusCode !in setOf(404, 409, 410)) throw remote
            return defer(entry)
        } catch (_: RemoteMismatch) {
            return defer(entry)
        }
        if (retry.exists()) check(retry.delete())
        return result
    }

    private suspend fun publishActive(entry: LateMediaOutboxEntry): LateMediaPublishResult {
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
            if (!drive.get(descriptor.packId).contentEquals(staged.pack)) throw RemoteMismatch()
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
        internal const val RETRY_DELAY = 24L * 60 * 60 * 1000
        private const val MAX_PARKED = 8
        private const val MAX_RETRY_MARKERS_PER_SWEEP = 32
        private const val MAX_QUARANTINED_STAGES = 8
        private val RETRY_NAME = Regex("[0-9a-f]{64}[.]retry")
        private val PARKED_NAME = Regex("[0-9a-f]{64}[.]json")
        private const val MAX_STAGE = 8 * 1024 * 1024
        private const val PACK_PREFIX = "folio-v2-pack-"
    }
}
