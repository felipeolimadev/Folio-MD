package com.felipeserver.nous_readitlater.sync

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import org.json.JSONObject

internal enum class LateMediaDisposition { Waiting, Stale, Ready, Present }
internal data class LateMediaReplayPage(val cursor: String, val failures: Int, val quarantined: Int = 0, val deferred: Int = 0)

/**
 * Account-scoped inbox. Discovery is durable before the Drive cursor moves.
 * Deferred entries remain in the inbox; a round-robin cursor prevents them
 * from starving later images. Completed references are audited for local loss.
 */
internal class DriveLateMediaReceiver(
    root: File,
    accountId: String,
    private val get: suspend (String) -> ByteArray,
    private val active: suspend () -> Unit,
    private val classify: suspend (DriveLateMedia) -> LateMediaDisposition,
    private val restore: suspend (DriveLateMedia, ByteArray) -> Boolean,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val directory = File(root, DriveV2Codec.hash(accountId.encodeToByteArray()))
    private val inbox = File(directory, "inbox")
    private val completed = File(directory, "completed")
    private val rejected = File(directory, "rejected")

    fun record(ref: DriveFileRef) {
        if (ref.removed || !ref.name.startsWith(DriveLateMedia.PREFIX)) return
        if (!DriveV2Codec.validId(ref.id) ||
            !ref.name.removePrefix(DriveLateMedia.PREFIX).matches(Regex("[0-9a-f]{64}"))) {
            android.util.Log.w("FolioSyncV2", "Ignored malformed late-media object name")
            return
        }
        val key = DriveV2Codec.hash(ref.id.encodeToByteArray())
        if (File(completed, key).isFile || File(inbox, key).isFile || File(rejected, key).isFile) return
        DriveV2Codec.atomicWrite(File(inbox, key),
            JSONObject().put("id", ref.id).put("name", ref.name).toString().encodeToByteArray())
    }

    private fun readRef(file: File): JSONObject {
        val stored = file.inputStream().use { DriveV2Codec.readBounded(it, MAX_RECEIPT_BYTES) }
        val expanded = if (stored.size >= 2 && stored[0] == GZIP_MAGIC_1 && stored[1] == GZIP_MAGIC_2) {
            GZIPInputStream(ByteArrayInputStream(stored)).use {
                DriveV2Codec.readBounded(it, MAX_RECEIPT_BYTES)
            }
        } else stored
        return JSONObject(expanded.decodeToString())
    }

    private fun cachedDescriptor(ref: JSONObject): ByteArray? =
        if (ref.has("descriptor")) Base64.getDecoder().decode(ref.getString("descriptor")) else null

    private fun writeRef(file: File, ref: JSONObject) {
        val raw = ref.toString().encodeToByteArray()
        check(raw.size <= MAX_RECEIPT_BYTES) { "Late-media receipt exceeds the supported size." }
        val compressed = ByteArrayOutputStream().use { output ->
            GZIPOutputStream(output).use { it.write(raw) }
            output.toByteArray()
        }
        // Preserve small receipts as plain JSON; compress only when it saves space.
        DriveV2Codec.atomicWrite(file, if (compressed.size < raw.size) compressed else raw)
    }

    private fun finish(file: File, ref: JSONObject, bytes: ByteArray, stale: Boolean = false) {
        // Store the original verified wire bytes. A later audit needs no Drive
        // request for a healthy local image. Persist before the atomic rename.
        ref.remove("missingAttempts")
        ref.remove("retryAfter")
        if (stale) {
            // The hashed filename is the deduplication key; terminal receipts
            // need no descriptor, article ID or other retained content.
            DriveV2Codec.atomicWrite(file, ByteArray(0))
        } else {
            ref.put("descriptor", Base64.getEncoder().encodeToString(bytes))
            ref.put("terminal", false)
            writeRef(file, ref)
        }
        completed.mkdirs()
        Files.move(file.toPath(), File(completed, file.name).toPath(),
            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }

    /**
     * Terminal stale receipts are zero-byte dedup markers. They can be forgotten
     * after a grace period: if Drive rediscovers the descriptor, replay safely
     * classifies it again. Healthy descriptor receipts remain for local-loss repair.
     */
    private suspend fun pruneTerminalReceipts() {
        active()
        if (!completed.isDirectory || runCatching { Files.isSymbolicLink(completed.toPath()) }.getOrDefault(true)) {
            return
        }
        val cutoff = now() - TERMINAL_RECEIPT_RETENTION_MILLIS
        if (cutoff <= 0L) return
        val page = BoundedDirectoryPage.oldest(completed, MAX_TERMINAL_RECEIPTS_PER_SWEEP) { name ->
            val file = File(completed, name)
            name.matches(COMPLETED_NAME) &&
                !runCatching { Files.isSymbolicLink(file.toPath()) }.getOrDefault(true) &&
                file.isFile && file.length() == 0L && file.lastModified() in 1L..cutoff
        } ?: return
        for (file in page.files) {
            active()
            if (runCatching { Files.isSymbolicLink(completed.toPath()) }.getOrDefault(true)) return
            val stillTerminalAndExpired = runCatching {
                !Files.isSymbolicLink(file.toPath()) && file.isFile &&
                    file.length() == 0L && file.lastModified() in 1L..cutoff
            }.getOrDefault(false)
            if (stillTerminalAndExpired) runCatching { file.delete() }
        }
    }

    /**
     * Bounded rotating audit of completed references. Legacy receipts contain
     * only the remote ref; requeue them once to obtain a verified descriptor.
     * No downloads here; replay retains the existing per-session network cap.
     */
    suspend fun auditCompleted(after: String, limit: Int = 4): LateMediaReplayPage {
        require(limit in 1..8)
        active()
        if (!completed.isDirectory ||
            runCatching { Files.isSymbolicLink(completed.toPath()) }.getOrDefault(true)) {
            return LateMediaReplayPage("", 0)
        }
        val files = BoundedDirectoryPage.after(completed, after, limit) {
            it.matches(COMPLETED_NAME)
        }?.files.orEmpty()
        var failures = 0
        for (file in files) {
            active()
            try {
                if (file.length() == 0L) continue
                val ref = readRef(file)
                if (ref.optBoolean("terminal")) {
                    DriveV2Codec.atomicWrite(file, ByteArray(0))
                    continue
                }
                val bytes = cachedDescriptor(ref)
                val disposition = if (bytes == null) null else
                    classify(DriveLateMedia.decode(ref.getString("name"), bytes))
                when (disposition) {
                    null, LateMediaDisposition.Ready -> {
                        inbox.mkdirs()
                        Files.move(file.toPath(), File(inbox, file.name).toPath(),
                            StandardCopyOption.ATOMIC_MOVE)
                    }
                    LateMediaDisposition.Stale -> {
                        DriveV2Codec.atomicWrite(file, ByteArray(0))
                    }
                    LateMediaDisposition.Waiting, LateMediaDisposition.Present -> Unit
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failures++
            }
        }
        pruneTerminalReceipts()
        return LateMediaReplayPage(if (files.size < limit) "" else files.last().name, failures)
    }

    private class InvalidWire(cause: Exception) : Exception(cause)

    // Only parsing/verification of bytes already fetched is permanent.
    // Network, filesystem and repository exceptions retain their retry semantics.
    private fun <T> validate(block: () -> T): T = try {
        block()
    } catch (e: IllegalArgumentException) {
        throw InvalidWire(e)
    } catch (e: org.json.JSONException) {
        throw InvalidWire(e)
    } catch (e: java.io.IOException) {
        throw InvalidWire(e)
    }

    suspend fun replay(after: String, limit: Int = 4): LateMediaReplayPage {
        require(limit in 1..8)
        val files = BoundedDirectoryPage.after(inbox, after, limit) {
            it.matches(COMPLETED_NAME)
        }?.files.orEmpty()
        var failures = 0
        var quarantined = 0
        var deferred = 0
        for (file in files) {
            active()
            var currentRef: JSONObject? = null
            try {
                if (file.length() == 0L) {
                    completed.mkdirs()
                    Files.move(file.toPath(), File(completed, file.name).toPath(),
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                    continue
                }
                val ref = readRef(file)
                currentRef = ref
                val clock = now()
                // Clamp implausible future timestamps after a wall-clock change.
                if (ref.optLong("retryAfter", 0L) in (clock + 1)..(clock + MAX_MISSING_DELAY)) {
                    deferred++
                    continue
                }
                val descriptorBytes = cachedDescriptor(ref) ?: get(ref.getString("id"))
                val descriptor = validate { DriveLateMedia.decode(ref.getString("name"), descriptorBytes) }
                // Retain validated descriptor on deferred pack reads.
                ref.put("descriptor", Base64.getEncoder().encodeToString(descriptorBytes))
                when (classify(descriptor)) {
                    LateMediaDisposition.Waiting -> Unit
                    LateMediaDisposition.Stale -> finish(file, ref, descriptorBytes, stale = true)
                    LateMediaDisposition.Present -> finish(file, ref, descriptorBytes)
                    LateMediaDisposition.Ready -> {
                        val pack = get(descriptor.packId)
                        val bytes = validate { descriptor.verifyImage(pack) }
                        active()
                        if (restore(descriptor, bytes)) finish(file, ref, descriptorBytes)
                        // A race at commit leaves the entry for classification next time.
                    }
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: InvalidWire) {
                // Immutable invalid payload: retain the reference for diagnosis,
                // but never repeatedly download it or fail text synchronization.
                try {
                    rejected.mkdirs()
                    Files.move(file.toPath(), File(rejected, file.name).toPath(),
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                    quarantined++
                    android.util.Log.w("FolioSyncV2", "Quarantined invalid late-media payload")
                } catch (_: java.io.IOException) { failures++ }
            } catch (auth: DriveAuthorizationException) {
                throw auth
            } catch (remote: DriveApiException) {
                if (remote.statusCode == 401) throw remote
                val ref = currentRef
                if (remote.statusCode in setOf(404, 410) && ref != null) {
                    // A missing object may return. Never delete its reference or
                    // report text failure. Persist backoff across worker restarts.
                    val attempts = (ref.optInt("missingAttempts").coerceIn(0, 6) + 1).coerceAtMost(6)
                    val delay = (MISSING_DELAY * (1L shl (attempts - 1))).coerceAtMost(MAX_MISSING_DELAY)
                    ref.put("missingAttempts", attempts).put("retryAfter", now() + delay)
                    try {
                        writeRef(file, ref)
                        deferred++
                    } catch (_: java.io.IOException) { failures++ }
                } else {
                    failures++
                }
            } catch (_: Exception) {
                // Keep the reference for retry. One failing object must not starve
                // the rest of this page. Caller persists cursor before reporting failure.
                failures++
            }
        }
        return LateMediaReplayPage(if (files.size < limit) "" else files.last().name, failures, quarantined, deferred)
    }

    companion object {
        private val COMPLETED_NAME = Regex("[0-9a-f]{64}")
        private const val GZIP_MAGIC_1: Byte = 0x1f
        private val GZIP_MAGIC_2: Byte = 0x8b.toByte()
        private const val MAX_RECEIPT_BYTES = 128 * 1024
        internal const val MISSING_DELAY = 6L * 60 * 60 * 1000
        internal const val MAX_MISSING_DELAY = 7L * 24 * 60 * 60 * 1000
        internal const val TERMINAL_RECEIPT_RETENTION_MILLIS = 30L * 24 * 60 * 60 * 1000
        internal const val MAX_TERMINAL_RECEIPTS_PER_SWEEP = 32
    }

}
