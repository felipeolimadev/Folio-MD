package com.felipeserver.nous_readitlater.sync

import android.content.Context
import android.util.Log
import com.felipeserver.nous_readitlater.ReaderApplication
import com.felipeserver.nous_readitlater.data.ArticleRepository
import com.felipeserver.nous_readitlater.data.SyncChange
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.coroutineContext

/**
 * V2: inline compressed text and compacted operations, optional independent media packs,
 * durable outgoing journal, change cursor and immutable covering checkpoints.
 * V1 files are deliberately ignored and never deleted.
 */
internal class DriveSyncEngine(
    context: Context,
    private val accountId: String,
    private val drive: DriveSyncTransport,
    private val repository: ArticleRepository = (context.applicationContext as ReaderApplication).articleRepository,
    private val snapshotInterval: Int = 128,
    private val media: SyncMediaStore = SyncMediaStore(context.applicationContext),
    private val state: android.content.SharedPreferences = context.applicationContext.getSharedPreferences(
        "drive_v2_" + DriveV2Codec.hash(accountId.encodeToByteArray()), Context.MODE_PRIVATE),
    private val root: File = File(context.applicationContext.filesDir, "drive-v2/" + DriveV2Codec.hash(accountId.encodeToByteArray())),
    private val onDownloadProgress: (DriveDownloadProgress) -> Unit = {},
    private val isSessionCurrent: () -> Boolean = { true },
    private val sessionGeneration: Long = -1L,
) {
    private val app = context.applicationContext
    private val cache = File(root, "documents")
    private val journal = File(root, "outgoing")
    private val mediaQueue = File(root, "media")
    private val slots = Semaphore(8)
    private val seen = linkedSetOf<String>()
    private val packIndex = mutableMapOf<String, String>()
    private val reservedIds = ArrayDeque<String>()
    private val requests = AtomicInteger()
    private val bytesIn = AtomicLong()
    private val bytesOut = AtomicLong()
    private var restored = 0

    private val lateReceiver = DriveLateMediaReceiver(File(root, "late-incoming"), accountId,
        get = ::get, active = ::active,
        classify = { repository.classifyLateMedia(accountId, it) },
        restore = { descriptor, bytes -> repository.restoreLateSyncImage(accountId, descriptor, bytes, isSessionCurrent) })
    private val legacyMediaRepair = DriveLegacyMediaRepair(cache, state, ::get, ::active,
        classify = { repository.classifyLateMedia(accountId, it) },
        restore = { descriptor, bytes -> repository.restoreLateSyncImage(accountId, descriptor, bytes, isSessionCurrent) })
    private val measuredLateTransport = object : DriveSyncTransport by drive {
        override suspend fun get(id: String) = this@DriveSyncEngine.get(id)
        override suspend fun generateId() = call { drive.generateId() }
        override suspend fun findFile(name: String) = call { drive.findFile(name) }
        override suspend fun create(id: String, name: String, mime: String, bytes: ByteArray) {
            call { drive.create(id, name, mime, bytes) }
            bytesOut.addAndGet(bytes.size.toLong())
        }
    }
    private val latePublisher = DriveLateMediaPublisher(File(root, "late-outgoing"), accountId,
        measuredLateTransport, ::active, repository::isCurrentLateMedia, repository::readCurrentLateMedia)


    suspend fun sync(): Unit = withContext(Dispatchers.IO) {
        active()
        val started = System.nanoTime()
        root.mkdirs()
        requests.set(0); bytesIn.set(0); bytesOut.set(0); restored = 0
        seen.clear()
        seen.addAll(state.getStringSet("seen", emptySet()).orEmpty())
        onDownloadProgress(DriveDownloadProgress(null, 0))
        pull()
        publishJournal()
        publishPending()
        maybeSnapshot()
        restoreMedia()
        active()
        legacyMediaRepair.scan()
        active()
        // Bootstrap existing accounts whose saved changes cursor predates this
        // object type; new changes are journaled independently of that scan.
        bootstrapLateMedia()
        val audited = lateReceiver.auditCompleted(state.getString("late_media_audit", "").orEmpty())
        active()
        check(state.edit().putString("late_media_audit", audited.cursor).commit())
        val received = lateReceiver.replay(state.getString("late_media_receive", "").orEmpty())
        active()
        check(state.edit().putString("late_media_receive", received.cursor).commit())
        val nextMediaCursor = repository.discoverLateMediaPage(
            accountId, state.getString("late_media_scan", "").orEmpty(), sessionIsCurrent = isSessionCurrent,
        )
        active()
        check(state.edit().putString("late_media_scan", nextMediaCursor).commit())
        publishLateMedia()
        Log.i("FolioSyncV2", "lateMediaQuarantined=" + received.quarantined +
            " lateMediaAuditFailures=" + audited.failures +
            " lateMediaDeferred=" + received.deferred)
        check(received.failures == 0) { "Late media transfer pending retry" }
        onDownloadProgress(DriveDownloadProgress(restored, restored))
        active()
        check(state.edit().putLong(KEY_SUCCESS, System.currentTimeMillis())
            .putLong(KEY_SUCCESS_GENERATION, sessionGeneration).commit())
        Log.i("FolioSyncV2", "elapsedMs=" + (System.nanoTime() - started) / 1_000_000 +
            " requests=" + requests.get() + " downloadBytes=" + bytesIn.get() + " uploadBytes=" + bytesOut.get())
    }

    private suspend fun active() {
        coroutineContext.ensureActive()
        if (!isSessionCurrent() || repository.currentSyncAccount() != accountId) {
            throw CancellationException("Drive session changed")
        }
    }

    private suspend fun <T> call(block: suspend () -> T): T = slots.withPermit {
        active()
        requests.incrementAndGet()
        val result = block()
        // A request may finish after disconnect/reconnect. Do not consume its
        // response or start another stage under the superseded session.
        active()
        result
    }
    private suspend fun get(id: String): ByteArray = call { drive.get(id) }.also { bytesIn.addAndGet(it.size.toLong()) }
    private suspend fun create(id: String, name: String, mime: String, bytes: ByteArray) {
        call { createOrVerify(drive, id, name, mime, bytes) }
        bytesOut.addAndGet(bytes.size.toLong())
    }
    private fun persist(cursor: String? = null, snapshotCount: Int? = null) {
        val edit = state.edit().putStringSet("seen", seen.toSet())
        if (cursor != null) edit.putString("cursor", cursor)
        if (snapshotCount != null) edit.putInt("snapshot_count", snapshotCount)
        check(edit.commit())
    }
    private fun cacheFile(id: String) = File(cache, DriveV2Codec.hash(id.encodeToByteArray()) + ".gz")
    private fun saveDoc(id: String, doc: JSONObject) {
        DriveV2Codec.atomicWrite(cacheFile(id), DriveV2Codec.encode(JSONObject().put("id", id).put("doc", doc)))
    }

    private suspend fun pull() {
        val cursor = state.getString("cursor", null)
        if (cursor != null) {
            try { drain(cursor); return } catch (_: InvalidDriveCursorException) { /* rescan */ }
        }
        val start = call { drive.startCursor() }
        var page: String? = null
        val refs = mutableListOf<DriveFileRef>()
        do {
            val batch = call { drive.listFiles(page) }
            refs += batch.files.filter { !it.removed && it.name.startsWith(DriveV2Codec.PREFIX) }
            page = batch.nextPage
        } while (page != null)
        refs.filter { it.name.startsWith(PACK) }.forEach { packIndex[it.name] = it.id }
        // Snapshot coverage uses exact segment IDs, not timestamps or a global last-writer pointer.
        val newest = refs.filter { it.name.startsWith(SNAPSHOT) }.maxByOrNull { it.modifiedTime.orEmpty() }
        if (newest != null && !cacheFile(newest.id).isFile) {
            val doc = document(newest.id, newest.name, SNAPSHOT)
            apply(DriveV2Codec.objects(doc.getJSONArray("ops")))
            saveDoc(newest.id, doc)
            seen.addAll(DriveV2Codec.strings(doc.getJSONArray("covered")))
            persist(snapshotCount = seen.size)
        }
        receive(refs.filter { it.name.startsWith(SEGMENT) })
        active()
        refs.filter { it.name.startsWith(DriveLateMedia.PREFIX) }.forEach(lateReceiver::record)
        check(state.edit().putBoolean("late_media_bootstrapped", true).remove("late_media_list_page").commit())
        drain(start)
    }

    private suspend fun drain(start: String) {
        var cursor = start
        while (true) {
            val page = call { drive.changes(cursor) }
            page.files.filter { !it.removed && it.name.startsWith(PACK) }.forEach { packIndex[it.name] = it.id }
            receive(page.files.filter { !it.removed && it.name.startsWith(SEGMENT) }.map { DriveFileRef(it.id, it.name) })
            active()
            page.files.filter { !it.removed && it.name.startsWith(DriveLateMedia.PREFIX) }
                .forEach { lateReceiver.record(DriveFileRef(it.id, it.name)) }
            val next = page.nextPage
            persist(next ?: requireNotNull(page.newStartCursor))
            if (next == null) return
            cursor = next
        }
    }

    private suspend fun bootstrapLateMedia() {
        if (state.getBoolean("late_media_bootstrapped", false)) return
        val page = state.getString("late_media_list_page", null)
        val batch = try { call { drive.listFiles(page) } }
        catch (failure: DriveApiException) {
            if (page != null && failure.statusCode == 400) {
                check(state.edit().remove("late_media_list_page").commit())
                return
            }
            throw failure
        }
        active()
        batch.files.filter { !it.removed && it.name.startsWith(DriveLateMedia.PREFIX) }
            .forEach(lateReceiver::record)
        val edit = state.edit()
        if (batch.nextPage == null) edit.putBoolean("late_media_bootstrapped", true).remove("late_media_list_page")
        else edit.putString("late_media_list_page", batch.nextPage)
        check(edit.commit())
    }

    private suspend fun publishLateMedia() {
        latePublisher.maintainDeferred()
        var deferred = 0
        val pending = latePublisher.pendingEntry()
        if (pending != null && latePublisher.publish(pending) == LateMediaPublishResult.Deferred) deferred++
        val limit = if (pending == null) 4 else 3
        val rows = repository.lateMediaPage(accountId, state.getString("late_media_send", "").orEmpty(), limit)
        for (row in rows) {
            active()
            if (latePublisher.publish(row) == LateMediaPublishResult.Deferred) deferred++
            // Completed/missing/stale/deferred entries are revisited on a later sweep.
            // Transient transfer failure leaves the stage and cursor unchanged.
            check(state.edit().putString("late_media_send", row.id).commit())
        }
        if (rows.size < limit) check(state.edit().putString("late_media_send", "").commit())
        Log.i("FolioSyncV2", "lateMediaSendDeferred=" + deferred)
    }

    private suspend fun document(id: String, name: String, prefix: String): JSONObject {
        val bytes = get(id)
        require(name == prefix + DriveV2Codec.hash(bytes)) { "V2 object checksum mismatch" }
        return DriveV2Codec.decode(bytes).also {
            require(it.getInt("version") == 2)
            require(it.getString("kind") == if (prefix == SNAPSHOT) "snapshot" else "segment")
        }
    }

    private suspend fun receive(refs: List<DriveFileRef>) {
        // Bounded batches for memory; requests are scheduled independently inside each batch.
        refs.distinctBy { it.id }.filter { it.id !in seen }.chunked(8).forEach { group ->
            val downloaded = coroutineScope { group.map { ref -> async {
                ref.id to document(ref.id, ref.name, SEGMENT)
            } }.awaitAll() }
            apply(downloaded.flatMap { DriveV2Codec.objects(it.second.getJSONArray("ops")) })
            downloaded.forEach { (id, doc) -> saveDoc(id, doc); seen += id }
            persist()
        }
    }

    private suspend fun apply(ops: List<JSONObject>) {
        active()
        val compacted = DriveV2Codec.compact(ops)
        val changedBodies = mutableSetOf<String>()
        compacted.forEach { op ->
            val id = op.getString("operationId")
            val article = op.getString("articleId")
            require(DriveV2Codec.validId(id) && DriveV2Codec.validId(article) && op.getLong("revision") > 0)
            if (op.getJSONObject("fields").has("primaryMarkdown") &&
                repository.needsSyncContent(accountId, article, op.getLong("revision"), id)) {
                changedBodies += article
                // Queue before text commit. Restart can restore media even if the cursor advanced.
                if (op.has("packs")) {
                    val entry = JSONObject().put("articleId", article).put("operationId", id)
                        .put("revision", op.getLong("revision")).put("packs", op.getJSONArray("packs"))
                    DriveV2Codec.atomicWrite(File(mediaQueue, id + ".gz"), DriveV2Codec.encode(entry))
                }
            }
        }
        if (changedBodies.isNotEmpty()) onDownloadProgress(DriveDownloadProgress(restored + changedBodies.size, restored))
        compacted.map(::toChange).chunked(128).forEach { repository.applyRemoteSync(accountId, it, isSessionCurrent) }
        restored += changedBodies.size
        onDownloadProgress(DriveDownloadProgress(restored, restored))
    }

    private fun toChange(op: JSONObject): SyncChange {
        val fields = op.getJSONObject("fields")
        return SyncChange(op.getString("articleId"), op.getString("operationId"), op.getLong("revision"),
            fields.keys().asSequence().associateWith { if (fields.isNull(it)) null else fields.getString(it) })
    }

    private suspend fun publishPending() {
        // Do not monopolize a Worker indefinitely if new writes arrive while syncing.
        repeat(32) {
            active()
            val pending = repository.readPendingSync(accountId, limit = 64)
            if (pending.isEmpty()) return
            val batch = mutableListOf<SyncChange>()
            var size = 0L
            for (change in pending) {
                val estimated = change.fields.values.sumOf { (it?.length ?: 0).toLong() * 3L } + 512
                if (batch.isNotEmpty() && (batch.size >= 64 || size + estimated > 2L * 1024 * 1024)) break
                batch += change
                size += estimated
            }
            stage(batch)
            publishJournal()
        }
    }

    private suspend fun stage(batch: List<SyncChange>) {
        check(!journal.exists())
        val staging = File(root, "outgoing-stage")
        staging.deleteRecursively()
        check(staging.mkdirs())
        val files = mutableListOf<JSONObject>()
        val ops = mutableListOf<JSONObject>()
        val stagedPacks = mutableMapOf<String, String>()
        suspend fun reserve(): String {
            if (reservedIds.isEmpty()) reservedIds.addAll(call { drive.generateIds(64) })
            return reservedIds.removeFirst()
        }
        suspend fun stageFile(name: String, bytes: ByteArray, mime: String): String {
            val id = reserve()
            val local = "object-" + files.size
            DriveV2Codec.atomicWrite(File(staging, local), bytes)
            files += JSONObject().put("id", id).put("name", name).put("mime", mime).put("local", local)
            return id
        }
        val raw = batch.map { change ->
            JSONObject().put("articleId", change.articleId).put("operationId", change.operationId)
                .put("revision", change.revision).put("fields", JSONObject().apply {
                    change.fields.forEach { (field, value) -> put(field, value ?: JSONObject.NULL) }
                })
        }
        for (op in DriveV2Codec.compact(raw)) {
            val article = op.getString("articleId")
            val fields = op.getJSONObject("fields")
            if (fields.has("primaryMarkdown") && !fields.isNull("primaryMarkdown")) {
                val packs = mutableListOf<JSONObject>()
                val articleUrl = repository.articleUrl(article)
                val images = media.localImages(article, fields.getString("primaryMarkdown"), articleUrl)
                    .filter { it.bytes.isNotEmpty() && it.bytes.size <= 20 * 1024 * 1024 && it.mimeType.startsWith("image/") }
                val groups = mutableListOf<List<SyncLocalImage>>()
                var group = mutableListOf<SyncLocalImage>()
                var total = 0L
                for (image in images) {
                    if (group.isNotEmpty() && total + image.bytes.size > DriveV2Codec.PACK_TARGET) {
                        groups += group; group = mutableListOf(); total = 0
                    }
                    group += image; total += image.bytes.size
                }
                if (group.isNotEmpty()) groups += group
                for (items in groups) {
                    val bytes = DriveV2Codec.mediaPack(items)
                    val hash = DriveV2Codec.hash(bytes)
                    val name = PACK + hash
                    val id = stagedPacks[name] ?: packIndex[name] ?: state.getString("pack:" + hash, null)
                        ?: call { drive.findFile(name) }?.id ?: stageFile(name, bytes, "application/zip")
                    stagedPacks[name] = id
                    packs += JSONObject().put("id", id).put("hash", hash).put("images",
                        DriveV2Codec.array(items.map { image ->
                            JSONObject().put("ref", image.originalRef).put("mime", image.mimeType)
                                .put("hash", DriveV2Codec.hash(image.bytes))
                        }))
                }
                if (packs.isNotEmpty()) op.put("packs", DriveV2Codec.array(packs))
            }
            ops += op
        }
        val doc = JSONObject().put("version", 2).put("kind", "segment").put("ops", DriveV2Codec.array(ops))
        val bytes = DriveV2Codec.encode(doc)
        stageFile(SEGMENT + DriveV2Codec.hash(bytes), bytes, "application/gzip")
        DriveV2Codec.atomicWrite(File(staging, "manifest.json"), JSONObject()
            .put("files", DriveV2Codec.array(files)).put("ack", JSONArray(batch.map { it.operationId }))
            .toString().encodeToByteArray())
        java.nio.file.Files.move(staging.toPath(), journal.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE)
    }

    private suspend fun publishJournal() {
        if (!journal.isDirectory) return
        active()
        val manifest = JSONObject(File(journal, "manifest.json").readText())
        val files = DriveV2Codec.objects(manifest.getJSONArray("files"))
        suspend fun upload(file: JSONObject) {
            val id = file.getString("id")
            val name = file.getString("name")
            val bytes = File(journal, file.getString("local")).readBytes()
            require(name.endsWith(DriveV2Codec.hash(bytes)))
            create(id, name, file.getString("mime"), bytes)
        }
        // Limit memory to three packs in flight; publish the descriptor only after all packs exist.
        files.dropLast(1).chunked(3).forEach { batch ->
            coroutineScope { batch.map { async { upload(it) } }.awaitAll() }
        }
        files.dropLast(1).forEach {
            val name = it.getString("name")
            val id = it.getString("id")
            packIndex[name] = id
            check(state.edit().putString("pack:" + name.removePrefix(PACK), id).commit())
        }
        val segment = files.last()
        upload(segment)
        val id = segment.getString("id")
        val doc = DriveV2Codec.decode(File(journal, segment.getString("local")).readBytes())
        saveDoc(id, doc)
        seen += id
        persist()
        active()
        repository.acknowledgeSync(accountId, DriveV2Codec.strings(manifest.getJSONArray("ack")).toList(), isSessionCurrent)
        // Atomic rename avoids leaving a half-deleted active journal on process death.
        val completed = File(root, "outgoing-complete")
        completed.deleteRecursively()
        java.nio.file.Files.move(journal.toPath(), completed.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE)
        completed.deleteRecursively()
    }

    private suspend fun maybeSnapshot() {
        if (seen.size - state.getInt("snapshot_count", 0) < snapshotInterval) return
        // Never claim coverage for a missing document. Snapshot is optional; old segments remain safe.
        val coverage = linkedSetOf<String>()
        var ops = emptyList<JSONObject>()
        var estimated = 0L
        for (file in cache.listFiles().orEmpty().filter { it.extension == "gz" }) {
            val wrapper = DriveV2Codec.decode(file.readBytes())
            val doc = wrapper.getJSONObject("doc")
            val id = wrapper.getString("id")
            if (doc.getString("kind") == "snapshot") coverage.addAll(DriveV2Codec.strings(doc.getJSONArray("covered")))
            else if (id in seen) coverage += id else continue
            val incoming = DriveV2Codec.objects(doc.getJSONArray("ops"))
            estimated += incoming.sumOf { it.toString().length.toLong() * 3L }
            if (estimated > 24L * 1024 * 1024) return // bounded checkpoint work, no destructive compaction
            ops = DriveV2Codec.compact(ops + incoming)
        }
        if (coverage != seen) return
        val doc = JSONObject().put("version", 2).put("kind", "snapshot")
            .put("covered", JSONArray(coverage.sorted())).put("ops", DriveV2Codec.array(ops))
        val bytes = DriveV2Codec.encode(doc)
        val name = SNAPSHOT + DriveV2Codec.hash(bytes)
        val existing = call { drive.findFile(name) }
        val id = existing?.id ?: call { drive.generateId() }.also { create(it, name, "application/gzip", bytes) }
        saveDoc(id, doc)
        persist(snapshotCount = seen.size)
        // Local-only removal: the durable covering checkpoint now contains every seen segment.
        cache.listFiles().orEmpty().filter { it.extension == "gz" && it != cacheFile(id) }.forEach { it.delete() }
    }

    private suspend fun restoreMedia() {
        // The text and change cursor are already committed. Progress through
        // each legacy pack independently; never let one missing pack starve
        // the incremental receiver or another article's initial restore.
        val after = state.getString("initial_media_cursor", "").orEmpty()
        val files = mediaQueue.listFiles().orEmpty().filter {
            it.isFile && it.name.endsWith(".gz") && it.name > after
        }.sortedBy { it.name }.take(4)
        var deferred = 0
        for (file in files) {
            active()
            val entry = try {
                DriveV2Codec.decode(file.inputStream().use { DriveV2Codec.readBounded(it, DriveV2Codec.LIMIT) })
            } catch (_: Exception) {
                // Retain an unreadable journal for diagnosis; advance the sweep.
                deferred++
                continue
            }
            try {
                val article = entry.getString("articleId")
                val revision = entry.getLong("revision")
                val operation = entry.getString("operationId")
                if (!repository.isCurrentSyncContent(accountId, article, revision, operation)) {
                    check(file.delete())
                    continue
                }
                val packs = entry.getJSONArray("packs")
                val next = entry.optInt("nextPack", 0)
                require(next in 0..packs.length())
                if (next == packs.length()) {
                    check(file.delete())
                    continue
                }
                val pack = packs.getJSONObject(next)
                val packId = pack.getString("id")
                val retryKey = "legacy_media_retry:" + DriveV2Codec.hash(
                    (operation + ":" + packId).encodeToByteArray())
                val now = System.currentTimeMillis()
                if (state.getLong(retryKey, 0L) in (now + 1)..(now + INITIAL_MEDIA_RETRY)) {
                    deferred++
                    continue
                }
                try {
                    val bytes = get(packId)
                    require(DriveV2Codec.hash(bytes) == pack.getString("hash"))
                    val images = DriveV2Codec.unpack(bytes)
                    if (repository.isCurrentSyncContent(accountId, article, revision, operation)) {
                        for (ref in DriveV2Codec.objects(pack.getJSONArray("images"))) {
                            active()
                            if (!repository.restoreCurrentSyncImage(accountId, article, revision, operation,
                                    ref.getString("ref"), ref.getString("mime"),
                                    requireNotNull(images[ref.getString("hash")]), sessionIsCurrent = isSessionCurrent)) break
                        }
                    }
                    active()
                    // Advance only after the entire pack has been processed.
                    // A crash before this write safely replays the same pack.
                    entry.put("nextPack", next + 1)
                    DriveV2Codec.atomicWrite(file, DriveV2Codec.encode(entry))
                    check(state.edit().remove(retryKey).commit())
                    if (next + 1 == packs.length()) check(file.delete())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (auth: DriveAuthorizationException) {
                    throw auth
                } catch (remote: DriveApiException) {
                    if (remote.statusCode == 401) throw remote
                    check(state.edit().putLong(retryKey, System.currentTimeMillis() + INITIAL_MEDIA_RETRY).commit())
                    deferred++
                } catch (_: Exception) {
                    check(state.edit().putLong(retryKey, System.currentTimeMillis() + INITIAL_MEDIA_RETRY).commit())
                    deferred++
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (auth: DriveAuthorizationException) {
                throw auth
            } catch (remote: DriveApiException) {
                throw remote
            } catch (_: Exception) {
                deferred++
            }
        }
        active()
        check(state.edit().putString("initial_media_cursor",
            if (files.size < 4) "" else files.last().name).commit())
        Log.i("FolioSyncV2", "initialMediaDeferred=" + deferred)
    }

    companion object {
        private const val INITIAL_MEDIA_RETRY = 24L * 60 * 60 * 1000
        const val KEY_SUCCESS = "last_success"
        private const val KEY_SUCCESS_GENERATION = "last_success_generation"
        private const val SEGMENT = "folio-v2-segment-"
        private const val PACK = "folio-v2-pack-"
        private const val SNAPSHOT = "folio-v2-snapshot-"
        fun lastSuccess(context: Context, accountId: String, generation: Long): Long {
            val prefs = context.getSharedPreferences(
                "drive_v2_" + DriveV2Codec.hash(accountId.encodeToByteArray()), Context.MODE_PRIVATE,
            )
            val storedGeneration = prefs.getLong(KEY_SUCCESS_GENERATION, Long.MIN_VALUE)
            return prefs.getLong(KEY_SUCCESS, 0L).takeIf {
                storedGeneration == generation || (storedGeneration == Long.MIN_VALUE && generation == 0L)
            } ?: 0L
        }
    }
}
