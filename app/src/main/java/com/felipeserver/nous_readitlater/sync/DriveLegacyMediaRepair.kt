package com.felipeserver.nous_readitlater.sync

import android.content.SharedPreferences
import android.util.Log
import java.io.File
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

/**
 * Recover eligible rasters from the existing verified V2 document cache.
 * This is independent of the original text restore queue, whose packs may
 * also include covers, local references or larger images.
 */
internal class DriveLegacyMediaRepair(
    private val documents: File,
    private val state: SharedPreferences,
    private val get: suspend (String) -> ByteArray,
    private val active: suspend () -> Unit,
    private val classify: suspend (DriveLateMedia) -> LateMediaDisposition,
    private val restore: suspend (DriveLateMedia, ByteArray) -> Boolean,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private data class Candidate(val op: JSONObject, val pack: JSONObject)

    suspend fun scan() {
        active()
        val previous = state.getString("legacy_media_document", "").orEmpty()
        val files = documents.listFiles().orEmpty().filter {
            it.isFile && it.name.matches(Regex("[0-9a-f]{64}[.]gz"))
        }.sortedBy { it.name }
        val file = files.firstOrNull { it.name >= previous }
        if (file == null) {
            advance("", 0)
            return
        }
        val offset = if (file.name == previous) state.getInt("legacy_media_offset", 0).coerceAtLeast(0) else 0
        val nextFile = files.firstOrNull { it.name > file.name }?.name.orEmpty()
        val candidates = try {
            val wrapper = DriveV2Codec.decode(file.inputStream().use { DriveV2Codec.readBounded(it, DriveV2Codec.LIMIT) })
            val doc = wrapper.getJSONObject("doc")
            DriveV2Codec.objects(doc.getJSONArray("ops")).asSequence()
                .filter { it.getJSONObject("fields").has("primaryMarkdown") && it.has("packs") }
                .flatMap { op -> DriveV2Codec.objects(op.getJSONArray("packs")).asSequence().map { Candidate(op, it) } }
                .drop(offset).take(PACKS_PER_SCAN + 1).toList()
        } catch (_: Exception) {
            // The cache also supports snapshots. Do not delete or rewrite it.
            Log.w("FolioSyncV2", "Legacy media audit could not read cached document")
            advance(nextFile, 0)
            return
        }
        for (candidate in candidates.take(PACKS_PER_SCAN)) {
            active()
            repair(candidate)
        }
        active()
        if (candidates.size > PACKS_PER_SCAN) advance(file.name, offset + PACKS_PER_SCAN)
        else advance(nextFile, 0)
    }

    private fun advance(file: String, offset: Int) {
        check(state.edit().putString("legacy_media_document", file)
            .putInt("legacy_media_offset", offset).commit())
    }

    private suspend fun repair(candidate: Candidate) {
        val op = candidate.op
        val pack = candidate.pack
        val descriptors = try {
            DriveV2Codec.objects(pack.getJSONArray("images")).mapNotNull { ref ->
                // Reuse the current-body eligibility guard without changing
                // the legacy multi-image wire format.
                runCatching {
                    DriveLateMedia(op.getString("articleId"), op.getLong("revision"),
                        op.getString("operationId"), ref.getString("ref"), ref.getString("mime"),
                        ref.getString("hash"), pack.getString("id"), pack.getString("hash"))
                }.getOrNull()
            }
        } catch (_: Exception) {
            Log.w("FolioSyncV2", "Invalid legacy media metadata")
            return
        }
        if (descriptors.isEmpty()) return
        val missing = descriptors.filter { classify(it) == LateMediaDisposition.Ready }
        if (missing.isEmpty()) return
        val key = "legacy_media_retry:" + DriveV2Codec.hash(
            (missing.first().bodyOperationId + ":" + missing.first().packId).encodeToByteArray())
        val clock = now()
        if (state.getLong(key, 0L) in (clock + 1)..(clock + RETRY_DELAY)) return
        try {
            active()
            val bytes = get(missing.first().packId)
            require(DriveV2Codec.hash(bytes) == missing.first().packHash)
            val images = DriveV2Codec.unpack(bytes)
            var unsupported = false
            for (descriptor in missing) {
                active()
                val image = requireNotNull(images[descriptor.imageHash])
                // Old packs can contain images larger than the offline policy.
                // Preserve them elsewhere; this repair path stays bounded.
                if (image.size !in 1..OfflineImagePolicy.MAX_IMAGE_BYTES ||
                    OfflineImagePolicy.rasterMime(image) != descriptor.mime) {
                    unsupported = true
                    continue
                }
                restore(descriptor, image)
            }
            if (unsupported) defer(key) else check(state.edit().remove(key).commit())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (auth: DriveAuthorizationException) {
            throw auth
        } catch (remote: DriveApiException) {
            if (remote.statusCode == 401) throw remote
            defer(key)
        } catch (_: Exception) {
            // Media-only repair failure must not prevent article sync.
            defer(key)
        }
    }

    private fun defer(key: String) {
        check(state.edit().putLong(key, now() + RETRY_DELAY).commit())
        Log.w("FolioSyncV2", "Legacy media repair deferred")
    }

    companion object {
        private const val PACKS_PER_SCAN = 4
        private const val RETRY_DELAY = 24L * 60 * 60 * 1000
    }
}
