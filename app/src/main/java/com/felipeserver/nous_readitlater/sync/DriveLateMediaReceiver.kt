package com.felipeserver.nous_readitlater.sync

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import org.json.JSONObject

internal enum class LateMediaDisposition { Waiting, Stale, Ready, Present }
internal data class LateMediaReplayPage(val cursor: String, val failures: Int, val quarantined: Int = 0)

/**
 * Account-scoped inbox. Discovery is durable before the Drive cursor moves.
 * Deferred entries remain in the inbox; a round-robin cursor prevents them
 * from starving later images. Completed objects are never downloaded again.
 */
internal class DriveLateMediaReceiver(
    root: File,
    accountId: String,
    private val get: suspend (String) -> ByteArray,
    private val active: suspend () -> Unit,
    private val classify: suspend (DriveLateMedia) -> LateMediaDisposition,
    private val restore: suspend (DriveLateMedia, ByteArray) -> Boolean,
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

    private fun finish(file: File) {
        completed.mkdirs()
        Files.move(file.toPath(), File(completed, file.name).toPath(),
            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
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
        val files = inbox.listFiles().orEmpty().filter {
            it.isFile && it.name.matches(Regex("[0-9a-f]{64}")) && it.name > after
        }.sortedBy { it.name }.take(limit)
        var failures = 0
        var quarantined = 0
        for (file in files) {
            active()
            try {
                val ref = JSONObject(file.inputStream().use { DriveV2Codec.readBounded(it, 4096) }.decodeToString())
                val descriptorBytes = get(ref.getString("id"))
                val descriptor = validate { DriveLateMedia.decode(ref.getString("name"), descriptorBytes) }
                when (classify(descriptor)) {
                    LateMediaDisposition.Waiting -> Unit
                    LateMediaDisposition.Stale, LateMediaDisposition.Present -> finish(file)
                    LateMediaDisposition.Ready -> {
                        val pack = get(descriptor.packId)
                        val bytes = validate { descriptor.verifyImage(pack) }
                        active()
                        if (restore(descriptor, bytes)) finish(file)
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
            } catch (_: Exception) {
                // Keep the reference for retry. One failing object must not starve
                // the rest of this page. Caller persists cursor before reporting failure.
                failures++
            }
        }
        return LateMediaReplayPage(if (files.size < limit) "" else files.last().name, failures, quarantined)
    }
}
