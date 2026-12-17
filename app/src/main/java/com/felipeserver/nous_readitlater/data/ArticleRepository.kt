package com.felipeserver.nous_readitlater.data

import android.content.Context
import com.felipeserver.nous_readitlater.processing.ArticleProcessor
import com.felipeserver.nous_readitlater.processing.CaptureRejectedException
import com.felipeserver.nous_readitlater.sync.SyncMediaStore
import com.felipeserver.nous_readitlater.sync.OfflineMediaJob
import com.felipeserver.nous_readitlater.sync.DriveLateMedia
import com.felipeserver.nous_readitlater.sync.LateMediaDisposition
import com.felipeserver.nous_readitlater.sync.OfflineImagePolicy
import com.felipeserver.nous_readitlater.sync.DriveV2Codec
import com.felipeserver.nous_readitlater.sync.lateMediaEntry
import com.felipeserver.nous_readitlater.sync.LateMediaOutboxEntry
import com.felipeserver.nous_readitlater.sync.SyncLocalImage
import com.felipeserver.nous_readitlater.network.PublicNetworkDns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import androidx.room.withTransaction
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.channels.awaitClose
import org.json.JSONObject
import org.json.JSONArray
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import java.nio.charset.CharacterCodingException
import java.util.UUID
import java.net.Proxy
import java.util.concurrent.TimeUnit

data class FetchedHtml(val html: String, val finalUrl: String)

class ArticleRepository(
    context: Context,
    private val dao: ArticleDao,
    private val processors: List<ArticleProcessor>,
    private val fetcher: HtmlFetcher = HttpHtmlFetcher(),
    private val database: ArticleDatabase = ArticleDatabase.get(context.applicationContext),
    private val syncPreferences: android.content.SharedPreferences = context.applicationContext.getSharedPreferences("account_sync", Context.MODE_PRIVATE),
    private val starterPreferences: android.content.SharedPreferences = context.applicationContext.getSharedPreferences("starter_articles", Context.MODE_PRIVATE),
    private val syncMediaStore: SyncMediaStore = SyncMediaStore(context.applicationContext),
    private val onArticleCaptured: (SavedArticle) -> Unit = {},
) {
    private val snapshotMaintenance = context.applicationContext.getSharedPreferences("snapshot_maintenance", Context.MODE_PRIVATE)
    private val snapshotStore = HtmlSnapshotStore(
        File(context.applicationContext.filesDir, "capture-snapshots"),
        loadCleanupCursor = { snapshotMaintenance.getString("cursor", null) },
        saveCleanupCursor = { cursor -> snapshotMaintenance.edit().putString("cursor", cursor).commit() },
    )
    private val previewStore = ArticlePreviewStore(File(context.applicationContext.filesDir, "article-previews"))
    private val syncDao = database.syncDao()
    private val annotationDao = database.annotationDao()
    private val organizationDao = database.organizationDao()
    private val legacyNotes = context.applicationContext.getSharedPreferences("folio_reader_notes", Context.MODE_PRIVATE)
    private val migratedNotes = context.applicationContext.getSharedPreferences("folio_reader_notes_migrated", Context.MODE_PRIVATE)
    private val captureMutex = Mutex()
    private val queueMutex = Mutex()
    private val captureQueueDao = database.captureQueueDao()
    private val starterMutex = Mutex()

    fun currentSyncAccount(): String? = syncPreferences.getString("active_account", null)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun observeSyncAccount(): Flow<String?> = callbackFlow {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "active_account") trySend(currentSyncAccount())
        }
        syncPreferences.registerOnSharedPreferenceChangeListener(listener)
        trySend(currentSyncAccount())
        awaitClose { syncPreferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()
    fun observePendingSyncCount(accountId: String): Flow<Int> = syncDao.observePendingCount(accountId).distinctUntilChanged()

    fun observeNewestPendingRevision(accountId: String): Flow<Long?> =
        syncDao.observeNewestPendingRevision(accountId).distinctUntilChanged()

    /** Snapshot the existing library into an account-specific outbox and bind it atomically. */
    suspend fun beginSync(accountId: String) = withContext(Dispatchers.IO) {
        require(accountId.isNotBlank())
        database.withTransaction {
            // Catalog records are independent sync entities, carried by the existing V2
            // operation envelope under reserved IDs rather than fake ArticleEntity rows.
            organizationDao.allCollections().forEach { collection ->
                val recordId = collectionRecordId(collection.id)
                val states = syncDao.states(accountId, recordId).associateBy { it.field }
                val fields = if (collection.deleted) mapOf("deleted" to "true")
                    else mapOf(COLLECTION_RECORD_FIELD to collection.syncValue())
                val changed = fields.filter { (field, value) ->
                    states["deleted"]?.toSyncFieldStamp()?.value != "true" &&
                        (states[field] == null || states[field]?.toSyncFieldStamp()?.value != value)
                }
                if (changed.isNotEmpty()) enqueueSync(accountId, recordId, changed)
            }
            organizationDao.allTags().forEach { tag ->
                val recordId = tagRecordId(tag.id)
                val states = syncDao.states(accountId, recordId).associateBy { it.field }
                val fields = if (tag.deleted) mapOf("deleted" to "true")
                    else mapOf(TAG_RECORD_FIELD to tag.syncValue())
                val changed = fields.filter { (field, value) ->
                    states["deleted"]?.toSyncFieldStamp()?.value != "true" &&
                        (states[field] == null || states[field]?.toSyncFieldStamp()?.value != value)
                }
                if (changed.isNotEmpty()) enqueueSync(accountId, recordId, changed)
            }
            dao.allArticles().forEach { article ->
                val states = syncDao.states(accountId, article.id).associateBy { it.field }
                val annotationFields = annotationDao.all(article.id).associate { ANNOTATION_PREFIX + it.id to it.syncValue() }
                val relationFields = buildMap<String, String?> {
                    organizationDao.collectionRelationsForArticle(article.id).forEach { relation ->
                        put(COLLECTION_MEMBERSHIP_PREFIX + relation.collectionId, if (relation.deleted) null else "true")
                    }
                    organizationDao.tagRelationsForArticle(article.id).forEach { relation ->
                        put(TAG_MEMBERSHIP_PREFIX + relation.tagId, if (relation.deleted) null else "true")
                    }
                }
                val fields = articleSyncFields(article) + annotationFields + relationFields
                val changed = fields.filter { (field, value) ->
                    if (field.startsWith(COLLECTION_MEMBERSHIP_PREFIX) || field.startsWith(TAG_MEMBERSHIP_PREFIX)) {
                        states[field] == null || states[field]?.toSyncFieldStamp()?.value != value
                    } else field !in states
                }
                if (changed.isNotEmpty()) enqueueSync(accountId, article.id, changed)
            }
            check(syncPreferences.edit().putString("active_account", accountId).commit()) {
                "Não foi possível persistir o vínculo de sincronização."
            }
        }
        // Migrate legacy notes after binding the new account, never to a previous account.
        dao.allArticles().forEach { migrateLegacyNotes(it.id) }
    }

    suspend fun disconnectSync(accountId: String) = withContext(Dispatchers.IO) {
        // Serialize account changes with guarded media writes and body merges.
        database.withTransaction {
            if (currentSyncAccount() == accountId) {
                check(syncPreferences.edit().remove("active_account").commit()) {
                    "Não foi possível persistir a desconexão."
                }
            }
        }
    }

    internal suspend fun articleUrl(articleId: String): String? = dao.getArticle(articleId)?.url

    suspend fun readPendingSync(accountId: String, limit: Int = Int.MAX_VALUE): List<SyncChange> = syncDao.pending(accountId, limit).map { row ->
        val json = JSONObject(row.fieldsJson)
        SyncChange(row.articleId, row.operationId, row.revision, json.keys().asSequence().associateWith { key ->
            if (json.isNull(key)) null else json.get(key).toString()
        })
    }

    suspend fun acknowledgeSync(
        accountId: String, operationIds: List<String>, sessionIsCurrent: () -> Boolean = { true },
    ) = withContext(Dispatchers.IO) {
        if (operationIds.isEmpty()) return@withContext
        database.withTransaction {
            if (currentSyncAccount() != accountId || !sessionIsCurrent()) {
                throw CancellationException("Drive session changed before acknowledging upload")
            }
            syncDao.acknowledge(accountId, operationIds)
        }
    }

    suspend fun needsSyncContent(accountId: String, articleId: String, revision: Long, operationId: String): Boolean {
        val states = syncDao.states(accountId, articleId).associateBy { it.field }
        val currentBody = states["primaryMarkdown"]
        if (currentBody != null && currentBody.revision == revision && currentBody.operationId == operationId) return false
        val current = states.mapValues { (_, row) -> row.toSyncFieldStamp() }
        return syncFieldWins("primaryMarkdown", SyncFieldStamp(revision, operationId, null), current)
    }

    suspend fun isCurrentSyncContent(accountId: String, articleId: String, revision: Long, operationId: String): Boolean {
        if (currentSyncAccount() != accountId) return false
        val states = syncDao.states(accountId, articleId).associateBy { it.field }
        val body = states["primaryMarkdown"]
        return states["deleted"]?.toSyncFieldStamp()?.value != "true" &&
            body?.revision == revision && body.operationId == operationId
    }

    /**
     * Recheck the exact winning body at the filesystem commit, not just before
     * the network request. Room serializes deletion, content replacement and
     * account binding with this write. No text/outbox revision is changed.
     */
    internal suspend fun restoreCurrentSyncImage(
        accountId: String, articleId: String, revision: Long, operationId: String,
        reference: String, mime: String, bytes: ByteArray,
        eligibleOnly: Boolean = false,
        sessionIsCurrent: () -> Boolean = { true },
    ): Boolean = database.withTransaction {
        if (!sessionIsCurrent() || !isCurrentSyncContent(accountId, articleId, revision, operationId)) return@withTransaction false
        val article = dao.getArticle(articleId) ?: return@withTransaction false
        val body = syncDao.states(accountId, articleId).firstOrNull { it.field == "primaryMarkdown" }
            ?.toSyncFieldStamp() ?: return@withTransaction false
        if (body.value != article.primaryMarkdown) return@withTransaction false
        if (eligibleOnly && reference !in OfflineImagePolicy.references(article.primaryMarkdown, article.url)) {
            return@withTransaction false
        }
        // Incremental media never replaces a valid local raster for the same
        // reference. This also prevents competing devices from oscillating it.
        if (!eligibleOnly || syncMediaStore.readCapturedImage(articleId, reference, article.url) == null) {
            syncMediaStore.saveRestored(articleId, reference, mime, bytes)
        }
        true
    }

    /** Media-only replay never changes a body stamp or resurrects a tombstone. */
    internal suspend fun restoreLateSyncImage(
        accountId: String, descriptor: DriveLateMedia, bytes: ByteArray,
        sessionIsCurrent: () -> Boolean = { true },
    ): Boolean {
        require(bytes.size in 1..OfflineImagePolicy.MAX_IMAGE_BYTES)
        require(DriveV2Codec.hash(bytes) == descriptor.imageHash)
        require(OfflineImagePolicy.rasterMime(bytes) == descriptor.mime)
        return restoreCurrentSyncImage(accountId, descriptor.articleId, descriptor.bodyRevision,
            descriptor.bodyOperationId, descriptor.reference, descriptor.mime, bytes,
            eligibleOnly = true, sessionIsCurrent = sessionIsCurrent)
    }

    internal suspend fun classifyLateMedia(accountId: String, descriptor: DriveLateMedia): LateMediaDisposition =
        database.withTransaction {
            if (currentSyncAccount() != accountId) throw CancellationException("Drive account changed")
            val states = syncDao.states(accountId, descriptor.articleId).associateBy { it.field }
            if (states["deleted"]?.toSyncFieldStamp()?.value == "true") return@withTransaction LateMediaDisposition.Stale
            val body = states["primaryMarkdown"]?.toSyncFieldStamp()
                ?: return@withTransaction LateMediaDisposition.Waiting
            if (body.revision != descriptor.bodyRevision || body.operationId != descriptor.bodyOperationId) {
                return@withTransaction if (syncFieldWins("primaryMarkdown",
                        SyncFieldStamp(descriptor.bodyRevision, descriptor.bodyOperationId, null),
                        states.mapValues { it.value.toSyncFieldStamp() }))
                    LateMediaDisposition.Waiting else LateMediaDisposition.Stale
            }
            val article = dao.getArticle(descriptor.articleId) ?: return@withTransaction LateMediaDisposition.Waiting
            if (body.value != article.primaryMarkdown) return@withTransaction LateMediaDisposition.Waiting
            if (descriptor.reference !in OfflineImagePolicy.references(article.primaryMarkdown, article.url))
                return@withTransaction LateMediaDisposition.Stale
            if (syncMediaStore.readCapturedImage(descriptor.articleId, descriptor.reference, article.url) != null)
                LateMediaDisposition.Present else LateMediaDisposition.Ready
        }

    internal suspend fun lateMediaPage(accountId: String, after: String, limit: Int): List<LateMediaOutboxEntry> {
        require(limit in 1..8)
        if (currentSyncAccount() != accountId) throw CancellationException("Drive account changed")
        return database.lateMediaOutboxDao().page(accountId, after, limit)
    }

    internal suspend fun isCurrentLateMedia(entry: LateMediaOutboxEntry): Boolean =
        database.withTransaction {
            if (!isCurrentSyncContent(entry.accountId, entry.articleId, entry.bodyRevision, entry.bodyOperationId))
                return@withTransaction false
            val body = syncDao.states(entry.accountId, entry.articleId)
                .firstOrNull { it.field == "primaryMarkdown" }?.toSyncFieldStamp() ?: return@withTransaction false
            val article = dao.getArticle(entry.articleId) ?: return@withTransaction false
            body.value == article.primaryMarkdown &&
                entry.reference in OfflineImagePolicy.references(article.primaryMarkdown, article.url)
        }

    internal suspend fun readCurrentLateMedia(entry: LateMediaOutboxEntry): SyncLocalImage? =
        withContext(Dispatchers.IO) {
            if (!isCurrentLateMedia(entry)) return@withContext null
            val article = dao.getArticle(entry.articleId) ?: return@withContext null
            val image = syncMediaStore.readCapturedImage(entry.articleId, entry.reference, article.url)
                ?: return@withContext null
            image.takeIf {
                lateMediaEntry(entry.accountId, entry.articleId, entry.bodyRevision, entry.bodyOperationId, it) == entry
                    && isCurrentLateMedia(entry)
            }
        }

    /**
     * Discover a bounded page of previously committed media jobs, including
     * files written just before process death. Cursor advancement belongs to
     * the account-scoped caller and happens only after the whole page succeeds.
     * Journal identity is deterministic; a replay never duplicates entries.
     */
    internal suspend fun discoverLateMediaPage(
        accountId: String, after: String, limit: Int = 8, sessionIsCurrent: () -> Boolean = { true },
    ): String = withContext(Dispatchers.IO) {
            require(limit in 1..8)
            fun checkAccount() {
                if (currentSyncAccount() != accountId || !sessionIsCurrent()) {
                    throw CancellationException("Drive session changed")
                }
            }
            checkAccount()
            val ids = database.offlineMediaDao().articleIdsAfter(after, limit)
            for (id in ids) {
                currentCoroutineContext().ensureActive()
                checkAccount()
                val body = database.withTransaction {
                    checkAccount()
                    val states = syncDao.states(accountId, id).associateBy { it.field }
                    val stamp = states["primaryMarkdown"]?.toSyncFieldStamp() ?: return@withTransaction null
                    val article = dao.getArticle(id) ?: return@withTransaction null
                    if (states["deleted"]?.toSyncFieldStamp()?.value == "true" ||
                        stamp.value != article.primaryMarkdown) return@withTransaction null
                    database.lateMediaOutboxDao().discardSuperseded(accountId, id, stamp.operationId, stamp.revision)
                    Triple(stamp, article.primaryMarkdown, article.url)
                } ?: continue
                for (reference in OfflineImagePolicy.references(body.second, body.third)) {
                    currentCoroutineContext().ensureActive()
                    checkAccount()
                    val image = syncMediaStore.readCapturedImage(id, reference, body.third) ?: continue
                    val entry = lateMediaEntry(accountId, id, body.first.revision, body.first.operationId, image)
                    database.withTransaction {
                        checkAccount()
                        val current = dao.getArticle(id)
                        if (isCurrentSyncContent(accountId, id, body.first.revision, body.first.operationId) &&
                            current != null && current.primaryMarkdown == body.second && current.url == body.third) {
                            database.lateMediaOutboxDao().insert(entry)
                        }
                    }
                }
            }
            checkAccount()
            if (ids.size < limit) "" else ids.last()
        }

    /** Apply all remote operations in one transaction; a failed page leaves neither fields nor progress partially applied. */
    suspend fun applyRemoteSync(
        accountId: String, changes: List<SyncChange>, sessionIsCurrent: () -> Boolean = { true },
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            if (currentSyncAccount() != accountId || !sessionIsCurrent()) {
                throw CancellationException("Drive session changed before applying remote changes")
            }
            changes.forEach { change ->
                val collectionId = collectionIdFromRecordId(change.articleId)
                val tagId = tagIdFromRecordId(change.articleId)
                // Reserved namespaces must never fall through and materialize as fake articles.
                if ((change.articleId.startsWith(COLLECTION_RECORD_PREFIX) && collectionId == null) ||
                    (change.articleId.startsWith(TAG_RECORD_PREFIX) && tagId == null) ||
                    change.revision <= 0L || change.operationId.isBlank()) return@forEach
                val validFields = change.fields.filter { (field, raw) ->
                    isValidOrganizationSyncField(collectionId, tagId, field, raw)
                }
                // Invalid payloads must not advance the account clock or poison later valid winners.
                if (validFields.isEmpty()) return@forEach
                val localClock = syncDao.clock(accountId) ?: 0L
                if (change.revision > localClock) syncDao.setClock(SyncClockEntity(accountId, change.revision))
                val isCatalogRecord = collectionId != null || tagId != null
                val existing = if (isCatalogRecord) null else dao.getArticle(change.articleId)
                val winners = syncDao.states(accountId, change.articleId).associateBy { it.field }.toMutableMap()
                val stamps = winners.mapValuesTo(mutableMapOf()) { (_, row) -> row.toSyncFieldStamp() }
                val accepted = linkedMapOf<String, String?>()
                validFields.forEach { (field, raw) ->
                    val incoming = SyncFieldStamp(change.revision, change.operationId, raw)
                    if (syncFieldWins(field, incoming, stamps)) {
                        accepted[field] = raw
                        syncDao.putState(SyncFieldStateEntity(accountId, change.articleId, field,
                            change.revision, change.operationId, raw?.let { JSONObject.quote(it) } ?: "null"))
                        winners[field] = SyncFieldStateEntity(accountId, change.articleId, field,
                            change.revision, change.operationId, raw?.let { JSONObject.quote(it) } ?: "null")
                        stamps[field] = incoming
                    }
                }
                if (collectionId != null) {
                    applyRemoteCollection(accountId, collectionId, stamps)
                } else if (tagId != null) {
                    applyRemoteTag(accountId, tagId, stamps)
                } else {
                    val isTombstoned = stamps["deleted"]?.value == "true"
                    if (isTombstoned) {
                        if (existing != null) dao.deleteArticle(change.articleId)
                    } else if (accepted.isNotEmpty()) {
                        val accumulated = stamps.mapValues { it.value.value }
                        val hasIdentity = existing != null || listOf("title", "url", "sourceKind", "primaryMarkdown")
                            .any { accumulated[it]?.isNotBlank() == true }
                        // Metadata can arrive before the original save operation. Wait for its timestamp.
                        if (hasIdentity && (existing != null || accumulated["createdAt"]?.toLongOrNull() != null)) {
                            applyArticleFields(existing, change.articleId, accumulated)
                            accumulated.forEach { (field, raw) ->
                                decodeAnnotation(change.articleId, field, raw)?.let { annotationDao.put(it) }
                            }
                            applyRemoteArticleRelations(change.articleId, stamps)
                        }
                    }
                }
            }
        }
    }

    fun previewFile(articleId: String): File? = previewStore.fileFor(articleId)?.takeIf(File::isFile)
        ?: syncMediaStore.resolveFile(articleId, SyncMediaStore.COVER_REF)?.takeIf(File::isFile)

    suspend fun ensurePreview(articleId: String): Unit = withContext(Dispatchers.IO) {
        if (previewStore.fileFor(articleId) != null) return@withContext
        val article = dao.getArticle(articleId) ?: return@withContext
        if (article.sourceKind != SourceKind.LINK.storedValue) return@withContext
        val snapshot = article.snapshotFile?.let(snapshotStore::read) ?: return@withContext
        val url = article.url ?: return@withContext
        try {
            previewStore.save(articleId, snapshot, url)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A missing preview must not make a saved article unavailable.
        }
    }

    fun observeArticles(): Flow<List<SavedArticle>> = dao.observeArticles().map { entities ->
        entities.map(ArticleEntity::toSavedArticle)
    }

    /** Import each initial article once per installation, even with Google sign-in configured.
     * Mark only successful captures (including an already saved or redirected URL).
     * Failed URLs remain eligible on the next launch; deleted samples are not resurrected.
     */
    suspend fun seedArticles(urls: List<String>) = withContext(Dispatchers.IO) {
        starterMutex.withLock {
            val imported = starterPreferences.getStringSet("imported_urls", emptySet()).orEmpty().toMutableSet()
            for (url in urls.distinct()) {
                currentCoroutineContext().ensureActive()
                if (url in imported) continue
                try {
                    captureLink(url)
                    imported.add(url)
                    // Persist after each success so interrupted launches resume where they stopped.
                    check(starterPreferences.edit().putStringSet("imported_urls", imported.toSet()).commit()) {
                        "Não foi possível persistir o progresso dos artigos iniciais."
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (exception: Exception) {
                    // A failed source must not block the other articles.
                    android.util.Log.w("FolioStarter", "Falha ao importar artigo inicial; será tentado novamente.", exception)
                }
            }
        }
    }

    fun observeArticleDetails(articleId: String): Flow<ArticleDetails?> =
        combine(dao.observeArticle(articleId), dao.observeResults(articleId)) { entity, results ->
            entity?.let { ArticleDetails(it.toSavedArticle(), results.map(ProcessingResultEntity::toSavedResult)) }
        }

    /**
     * Explicit selection from an already rendered page, never a link submission.
     * Keep URLs inside the selection as literal article content. No network fetch.
     * The caller must supply text the user explicitly chose to save.
     */
    internal suspend fun captureSelectedText(rawText: String): String = withContext(Dispatchers.IO) {
        require(rawText.isNotBlank()) { "O texto selecionado está vazio." }
        require(rawText.length <= 512 * 1024 && rawText.toByteArray(Charsets.UTF_8).size <= 512 * 1024) {
            "O texto selecionado excede o limite de 512 KiB."
        }
        captureText(rawText)
    }

    suspend fun captureSharedContent(rawText: String): String = withContext(Dispatchers.IO) {
        val input = SharedInputParser.parse(rawText)
            ?: throw IllegalArgumentException("O compartilhamento está vazio.")
        if (input.kind == SourceKind.TEXT) captureText(input.value) else captureLink(requireNotNull(input.url))
    }

    /**
     * Process a journaled capture. A worker may re-enter a running item after
     * process death. Lease validation occurs inside the article transaction.
     * Direct/manual capture keeps its previous behavior.
     */
    internal suspend fun captureQueued(id: String, retryTransient: Boolean = false): CaptureQueueEntry? = withContext(Dispatchers.IO) {
        queueMutex.withLock {
            val entry = captureQueueDao.get(id) ?: return@withLock null
            val raw = entry.payload ?: return@withLock entry
            val lease = CaptureLease(id, UUID.randomUUID().toString())
            if (captureQueueDao.begin(id, lease.token) != 1) return@withLock captureQueueDao.get(id)
            try {
                if (entry.selectedText) {
                    require(raw.isNotBlank() && raw.length <= 512 * 1024 &&
                        raw.toByteArray(Charsets.UTF_8).size <= 512 * 1024)
                    captureText(raw, lease)
                } else {
                    val input = requireNotNull(SharedInputParser.parse(raw))
                    if (input.kind == SourceKind.TEXT) captureText(input.value, lease)
                    else captureLink(requireNotNull(input.url), lease)
                }
            } catch (cancelled: CancellationException) {
                withContext(NonCancellable) { captureQueueDao.interrupt(id, lease.token) }
                throw cancelled
            } catch (_: CaptureLeaseLost) {
                // Another attempt or cancellation owns the item now.
            } catch (failure: Exception) {
                if (retryTransient && CaptureQueueRetry.shouldRetry(failure, entry.attempts + 1)) {
                    captureQueueDao.interrupt(id, lease.token)
                } else {
                    captureQueueDao.fail(id, lease.token, CaptureFailureCode.fromFailure(failure)?.storedValue)
                }
            }
            captureQueueDao.get(id)
        }
    }

    private suspend fun advanceCapture(lease: CaptureLease?, stage: CaptureStage) {
        if (lease != null && captureQueueDao.advance(lease.id, lease.token, stage.status) != 1) {
            throw CaptureLeaseLost()
        }
    }

    // Must be called within the transaction that establishes the article result.
    private suspend fun completeCapture(lease: CaptureLease?, articleId: String): String {
        if (lease != null && captureQueueDao.complete(lease.id, lease.token, articleId) != 1) {
            throw CaptureLeaseLost()
        }
        return articleId
    }

    private suspend fun captureText(text: String, lease: CaptureLease? = null): String {
        advanceCapture(lease, CaptureStage.Persisting)
        val id = UUID.randomUUID().toString()
        val title = text.lineSequence().firstOrNull { it.isNotBlank() }?.take(120) ?: "Texto compartilhado"
        val article = ArticleEntity(
                id = id,
                url = null,
                title = title,
                author = null,
                excerpt = null,
                sourceKind = SourceKind.TEXT.storedValue,
                snapshotFile = null,
                primaryMarkdown = text,
                primaryProcessor = null,
                createdAt = System.currentTimeMillis(),
            )
        database.withTransaction {
            dao.upsertArticle(article)
            currentSyncAccount()?.let { account -> enqueueSync(account, id, articleSyncFields(article)) }
            completeCapture(lease, id)
        }
        notifyCaptured(article)
        return id
    }

    private suspend fun findCapturedLinkId(url: String): String? {
        dao.findExactCapturedLinkId(url)?.let { return it }
        val identity = CaptureUrlIdentity.fromValidated(url)
        return dao.findEquivalentCapturedLinkId(identity.origin, identity.alternateOrigin, identity.suffix)
    }

    /**
     * Keep network/extraction outside the DB transaction. Commit only a readable article,
     * its processor variants and sync operation together. A duplicate capture reuses the
     * existing ID (including archived articles) without resetting reading state.
     */
    private suspend fun captureLink(url: String, lease: CaptureLease? = null): String = captureMutex.withLock {
        val normalized = SharedInputParser.validatedHttpUrl(url)
            ?: throw IllegalArgumentException("O link precisa ser HTTP ou HTTPS válido.")
        database.withTransaction {
            findCapturedLinkId(normalized)?.let { completeCapture(lease, it) }
        }?.let { return@withLock it }
        advanceCapture(lease, CaptureStage.Downloading)
        val fetched = fetcher.fetch(normalized)
        currentCoroutineContext().ensureActive()
        val finalUrl = SharedInputParser.validatedHttpUrl(fetched.finalUrl)
            ?: throw IllegalArgumentException("O destino do link não é HTTP(S) válido.")
        database.withTransaction {
            findCapturedLinkId(finalUrl)?.let { completeCapture(lease, it) }
        }?.let { return@withLock it }

        advanceCapture(lease, CaptureStage.Extracting)
        val successes = mutableListOf<Pair<ArticleProcessor, ProcessingOutput>>()
        val failures = mutableListOf<Pair<ArticleProcessor, String>>()
        var rejection: CaptureRejectedException? = null
        for (processor in processors) {
            currentCoroutineContext().ensureActive()
            try {
                val output = processor.process(fetched.html, finalUrl)
                require(output.markdown.isNotBlank()) { "O processador não encontrou conteúdo legível." }
                successes += processor to output
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (failure is CaptureRejectedException && rejection == null) rejection = failure
                failures += processor to (failure.message?.takeIf(String::isNotBlank)
                    ?: "Falha ao processar o artigo.")
            }
        }
        currentCoroutineContext().ensureActive()
        val (primaryProcessor, primary) = successes.firstOrNull()
            ?: throw (rejection ?: IllegalStateException("Não foi possível extrair um artigo legível. Tente novamente ou abra o site original."))
        val id = UUID.randomUUID().toString()
        advanceCapture(lease, CaptureStage.Persisting)
        val snapshotName = snapshotStore.write(id, fetched.html)
        val hostTitle = runCatching { URI(finalUrl).host }.getOrNull()?.removePrefix("www.") ?: "Artigo salvo"
        val article = ArticleEntity(
            id = id,
            url = finalUrl,
            title = successes.firstNotNullOfOrNull { (_, result) -> result.title?.takeIf(String::isNotBlank) } ?: hostTitle,
            author = successes.firstNotNullOfOrNull { (_, result) -> result.author?.takeIf(String::isNotBlank) },
            excerpt = successes.firstNotNullOfOrNull { (_, result) -> result.excerpt?.takeIf(String::isNotBlank) },
            sourceKind = SourceKind.LINK.storedValue,
            snapshotFile = snapshotName,
            primaryMarkdown = primary.markdown,
            primaryProcessor = primaryProcessor.id.storedValue,
            createdAt = System.currentTimeMillis(),
        )
        try {
            database.withTransaction {
                // Recheck after extraction: a sync operation may have inserted the URL.
                findCapturedLinkId(finalUrl)?.let { return@withTransaction completeCapture(lease, it) }
                dao.upsertArticle(article)
                database.offlineMediaDao().insert(OfflineMediaJob(id))
                successes.forEach { (processor, output) -> persistSuccessfulResult(id, processor, output) }
                failures.forEach { (processor, message) -> persistFailure(id, processor, message) }
                currentSyncAccount()?.let { account -> enqueueSync(account, id, articleSyncFields(article)) }
                completeCapture(lease, id)
            }.also { if (it == id) notifyCaptured(article) }
        } finally {
            // Cancellation can arrive after a successful COMMIT. Never remove a snapshot
            // referenced by a committed row; an uncertain DB read leaves an orphan for GC.
            withContext(NonCancellable) {
                if (runCatching { dao.getArticle(id) == null }.getOrDefault(false)) {
                    snapshotStore.delete(snapshotName)
                }
            }
        }
    }

    private fun notifyCaptured(article: ArticleEntity) {
        try { onArticleCaptured(article.toSavedArticle()) }
        catch (_: Exception) { /* optional prewarming cannot invalidate a committed capture */ }
    }

    /** Do not race the local capture's snapshot-write/Room-commit window. */
    internal suspend fun cleanupSnapshots(): Int = withContext(Dispatchers.IO) {
        captureMutex.withLock {
            snapshotStore.cleanupOrphans(
                referencedNames = { names -> dao.referencedSnapshotNames(names).toHashSet() },
            ) { name ->
                database.withTransaction {
                    if (dao.hasSnapshot(name.removeSuffix(".tmp")) || dao.hasSnapshot(name)) false
                    else snapshotStore.deleteOrphan(name)
                }
            }
        }
    }

    suspend fun reprocess(articleId: String, processorId: ProcessorId, selectResult: Boolean = false) = withContext(Dispatchers.IO) {
        val (article, previous, account) = database.withTransaction {
            Triple(
                dao.getArticle(articleId) ?: throw IllegalArgumentException("Artigo não encontrado."),
                dao.getResult(articleId, processorId.storedValue),
                currentSyncAccount(),
            )
        }
        val snapshot = article.snapshotFile?.let(snapshotStore::read)
            ?: throw IllegalStateException("A captura HTML não está disponível neste dispositivo.")
        val processor = processors.firstOrNull { it.id == processorId }
            ?: throw IllegalArgumentException("Processador não disponível.")

        // Compare article contentRevision and target-result mutationRevision, not reading progress/archive.
        // Monotonic revisions reject ABA edits that restore identical values while extraction is running.
        // Invoke only inside the same transaction as the prospective write.
        suspend fun stillCurrent(): Boolean {
            val current = dao.getArticle(articleId) ?: return false
            return currentSyncAccount() == account &&
                current.copy(archivedAt = article.archivedAt, isRead = article.isRead,
                    readProgress = article.readProgress, lastOpenedAt = article.lastOpenedAt) == article &&
                dao.getResult(articleId, processorId.storedValue) == previous
        }

        val output = try {
            processor.process(snapshot, article.url ?: throw IllegalStateException("O link do artigo está ausente."))
                .also { require(it.markdown.isNotBlank()) { "O processador não encontrou conteúdo legível." } }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (exception: Exception) {
            database.withTransaction {
                if (stillCurrent()) persistFailure(articleId, processor,
                    exception.message?.takeIf(String::isNotBlank) ?: "Falha ao reprocessar o artigo.")
            }
            throw exception
        }
        currentCoroutineContext().ensureActive()
        database.withTransaction {
            check(stillCurrent()) { "O artigo mudou durante o reprocessamento. Tente novamente." }
            persistSuccessfulResult(articleId, processor, output)
            val changes = linkedMapOf<String, String?>()
            if (selectResult || article.primaryProcessor == null) {
                dao.selectPrimary(articleId, processor.id.storedValue, output.markdown)
                changes["primaryMarkdown"] = output.markdown
                changes["primaryProcessor"] = processor.id.storedValue
            }
            dao.updateMetadata(articleId, output.title, output.author, output.excerpt, null)
            // Match updateMetadata: absent/empty values do not erase old metadata.
            output.title?.takeIf(String::isNotEmpty)?.let { changes["title"] = it }
            output.author?.let { changes["author"] = it }
            output.excerpt?.let { changes["excerpt"] = it }
            // Publish the chosen body, processor and metadata in one revision.
            account?.let { enqueueSync(it, articleId, changes) }
        }
    }

    suspend fun selectPrimary(articleId: String, processorId: String) {
        database.withTransaction {
            check(dao.getArticle(articleId) != null) { "Artigo não encontrado." }
            val result = dao.getResult(articleId, processorId)
            val markdown = result?.markdown?.takeIf(String::isNotBlank)
                ?: throw IllegalStateException("Este processador ainda não tem um resultado válido.")
            dao.selectPrimary(articleId, processorId, markdown)
            enqueueCurrentArticleFields(articleId, "primaryMarkdown" to markdown, "primaryProcessor" to processorId)
        }
    }

    suspend fun delete(articleId: String) {
        val article = dao.getArticle(articleId)
        database.withTransaction {
            currentSyncAccount()?.let { enqueueSync(it, articleId, mapOf("deleted" to "true")) }
            dao.deleteArticle(articleId)
        }
        article?.snapshotFile?.let { name ->
            database.withTransaction {
                if (!dao.hasSnapshot(name)) snapshotStore.delete(name)
            }
        }
        previewStore.delete(articleId)
    }

    suspend fun archive(articleId: String) {
        val archivedAt = System.currentTimeMillis()
        database.withTransaction {
            dao.archiveArticle(articleId, archivedAt)
            currentSyncAccount()?.let { enqueueSync(it, articleId, mapOf("archivedAt" to archivedAt.toString())) }
        }
    }

    suspend fun restore(articleId: String) {
        database.withTransaction {
            dao.restoreArticle(articleId)
            currentSyncAccount()?.let { enqueueSync(it, articleId, mapOf("archivedAt" to null)) }
        }
    }

    suspend fun setRead(articleId: String, isRead: Boolean) {
        database.withTransaction {
            dao.setRead(articleId, isRead)
            currentSyncAccount()?.let { enqueueSync(it, articleId, mapOf("isRead" to isRead.toString())) }
        }
    }

    suspend fun setFavorite(articleId: String, isFavorite: Boolean) {
        database.withTransaction {
            val before = dao.getArticle(articleId) ?: return@withTransaction
            if (before.isFavorite == isFavorite) return@withTransaction
            dao.setFavorite(articleId, isFavorite)
            currentSyncAccount()?.let { enqueueSync(it, articleId, mapOf("isFavorite" to isFavorite.toString())) }
        }
    }

    suspend fun setReadingProgress(articleId: String, fraction: Float, openedAt: Long? = null) {
        database.withTransaction {
            val before = dao.getArticle(articleId) ?: return@withTransaction
            val value = com.felipeserver.nous_readitlater.maximumReadProgress(before.readProgress, fraction)
            dao.setReadingProgress(articleId, value, openedAt)
            currentSyncAccount()?.let { account ->
                val fields = buildMap {
                    if (before?.readProgress != value) put("readProgress", value.toString())
                    if (openedAt != null && before?.lastOpenedAt != openedAt) put("lastOpenedAt", openedAt.toString())
                }
                if (fields.isNotEmpty()) enqueueSync(account, articleId, fields)
            }
        }
    }

    fun observeCollections(): Flow<List<FolioCollectionEntity>> = organizationDao.observeCollections()
    fun observeTags(): Flow<List<FolioTagEntity>> = organizationDao.observeTags()
    fun observeArticleCollections(articleId: String): Flow<List<FolioCollectionEntity>> =
        organizationDao.observeArticleCollections(articleId)
    fun observeArticleTags(articleId: String): Flow<List<FolioTagEntity>> =
        organizationDao.observeArticleTags(articleId)
    fun observeCollectionArticles(collectionId: String): Flow<List<SavedArticle>> =
        organizationDao.observeCollectionArticles(collectionId).map { it.map(ArticleEntity::toSavedArticle) }
    fun observeTagArticles(tagId: String): Flow<List<SavedArticle>> =
        organizationDao.observeTagArticles(tagId).map { it.map(ArticleEntity::toSavedArticle) }

    suspend fun createCollection(rawName: String): String = withContext(Dispatchers.IO) {
        val (name, normalizedName) = normalizeOrganizationName(rawName)
        database.withTransaction {
            organizationDao.findActiveCollection(normalizedName)?.let { return@withTransaction it.id }
            val id = UUID.randomUUID().toString()
            val collection = FolioCollectionEntity(id, name, normalizedName, System.currentTimeMillis())
            organizationDao.putCollection(collection)
            currentSyncAccount()?.let {
                enqueueSync(it, collectionRecordId(id), mapOf(COLLECTION_RECORD_FIELD to collection.syncValue()))
            }
            id
        }
    }

    suspend fun renameCollection(id: String, rawName: String) = withContext(Dispatchers.IO) {
        val (name, normalizedName) = normalizeOrganizationName(rawName)
        database.withTransaction {
            val old = organizationDao.getCollection(id) ?: return@withTransaction
            if (old.deleted) return@withTransaction
            val duplicate = organizationDao.findActiveCollection(normalizedName)
            require(duplicate == null || duplicate.id == id) { "Já existe uma coleção com esse nome." }
            val updated = old.copy(name = name, normalizedName = normalizedName)
            if (updated == old) return@withTransaction
            organizationDao.putCollection(updated)
            currentSyncAccount()?.let {
                enqueueSync(it, collectionRecordId(id), mapOf(COLLECTION_RECORD_FIELD to updated.syncValue()))
            }
        }
    }

    suspend fun deleteCollection(id: String) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val old = organizationDao.getCollection(id) ?: return@withTransaction
            if (old.deleted) return@withTransaction
            organizationDao.putCollection(old.copy(deleted = true))
            val account = currentSyncAccount()
            if (account != null) enqueueSync(account, collectionRecordId(id), mapOf("deleted" to "true"))
            var after = ""
            while (true) {
                val articleIds = organizationDao.activeCollectionArticleIdsPage(id, after, 128)
                if (articleIds.isEmpty()) break
                articleIds.forEach { articleId ->
                    organizationDao.putArticleCollection(ArticleCollectionEntity(articleId, id, deleted = true))
                    if (account != null) enqueueSync(
                        account, articleId, mapOf(COLLECTION_MEMBERSHIP_PREFIX + id to null),
                    )
                }
                after = articleIds.last()
                if (articleIds.size < 128) break
            }
        }
    }

    suspend fun setArticleCollection(articleId: String, collectionId: String, included: Boolean) =
        withContext(Dispatchers.IO) {
            database.withTransaction {
                checkNotNull(dao.getArticle(articleId)) { "Artigo não encontrado." }
                val collection = checkNotNull(organizationDao.getCollection(collectionId)) { "Coleção não encontrada." }
                require(!collection.deleted) { "A coleção foi removida." }
                val old = organizationDao.getArticleCollection(articleId, collectionId)
                if (old?.deleted == !included) return@withTransaction
                if (!included && old == null) return@withTransaction
                organizationDao.putArticleCollection(ArticleCollectionEntity(articleId, collectionId, deleted = !included))
                currentSyncAccount()?.let {
                    enqueueSync(it, articleId, mapOf(COLLECTION_MEMBERSHIP_PREFIX + collectionId to if (included) "true" else null))
                }
            }
        }

    suspend fun createTag(rawName: String): String = withContext(Dispatchers.IO) {
        val (name, normalizedName) = normalizeOrganizationName(rawName)
        database.withTransaction {
            organizationDao.findActiveTag(normalizedName)?.let { return@withTransaction it.id }
            val id = UUID.randomUUID().toString()
            val tag = FolioTagEntity(id, name, normalizedName, System.currentTimeMillis())
            organizationDao.putTag(tag)
            currentSyncAccount()?.let { enqueueSync(it, tagRecordId(id), mapOf(TAG_RECORD_FIELD to tag.syncValue())) }
            id
        }
    }

    suspend fun renameTag(id: String, rawName: String) = withContext(Dispatchers.IO) {
        val (name, normalizedName) = normalizeOrganizationName(rawName)
        database.withTransaction {
            val old = organizationDao.getTag(id) ?: return@withTransaction
            if (old.deleted) return@withTransaction
            val duplicate = organizationDao.findActiveTag(normalizedName)
            require(duplicate == null || duplicate.id == id) { "Já existe uma tag com esse nome." }
            val updated = old.copy(name = name, normalizedName = normalizedName)
            if (updated == old) return@withTransaction
            organizationDao.putTag(updated)
            currentSyncAccount()?.let { enqueueSync(it, tagRecordId(id), mapOf(TAG_RECORD_FIELD to updated.syncValue())) }
        }
    }

    suspend fun deleteTag(id: String) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val old = organizationDao.getTag(id) ?: return@withTransaction
            if (old.deleted) return@withTransaction
            organizationDao.putTag(old.copy(deleted = true))
            val account = currentSyncAccount()
            if (account != null) enqueueSync(account, tagRecordId(id), mapOf("deleted" to "true"))
            var after = ""
            while (true) {
                val articleIds = organizationDao.activeTagArticleIdsPage(id, after, 128)
                if (articleIds.isEmpty()) break
                articleIds.forEach { articleId ->
                    organizationDao.putArticleTag(ArticleTagEntity(articleId, id, deleted = true))
                    if (account != null) enqueueSync(
                        account, articleId, mapOf(TAG_MEMBERSHIP_PREFIX + id to null),
                    )
                }
                after = articleIds.last()
                if (articleIds.size < 128) break
            }
        }
    }

    suspend fun setArticleTag(articleId: String, tagId: String, included: Boolean) =
        withContext(Dispatchers.IO) {
            database.withTransaction {
                checkNotNull(dao.getArticle(articleId)) { "Artigo não encontrado." }
                val tag = checkNotNull(organizationDao.getTag(tagId)) { "Tag não encontrada." }
                require(!tag.deleted) { "A tag foi removida." }
                val old = organizationDao.getArticleTag(articleId, tagId)
                if (old?.deleted == !included) return@withTransaction
                if (!included && old == null) return@withTransaction
                organizationDao.putArticleTag(ArticleTagEntity(articleId, tagId, deleted = !included))
                currentSyncAccount()?.let {
                    enqueueSync(it, articleId, mapOf(TAG_MEMBERSHIP_PREFIX + tagId to if (included) "true" else null))
                }
            }
        }

    fun observeAnnotations(articleId: String): Flow<List<ReaderAnnotationEntity>> = annotationDao.observe(articleId)
    fun observeAllAnnotations(): Flow<List<ReaderAnnotationEntity>> = annotationDao.observeAll()

    suspend fun saveAnnotation(articleId: String, quote: String, note: String, block: Int?, id: String? = null) {
        require(quote.isNotBlank() || note.isNotBlank())
        require(quote.length <= 12000 && note.length <= 12000)
        database.withTransaction {
            checkNotNull(dao.getArticle(articleId))
            val key = id ?: UUID.randomUUID().toString()
            val previous = annotationDao.get(articleId, key)
            val annotation = ReaderAnnotationEntity(
                articleId, key, quote.trim(), note.trim(),
                block?.takeIf { it > 0 }, previous?.createdAt ?: System.currentTimeMillis(),
                highlightColor = previous?.highlightColor ?: ReaderHighlightColor.DEFAULT,
            )
            annotationDao.put(annotation)
            currentSyncAccount()?.let { enqueueSync(it, articleId, mapOf(ANNOTATION_PREFIX + key to annotation.syncValue())) }
        }
    }

    /** Change only the semantic color of a saved highlight; its quote and attached note remain untouched. */
    suspend fun setAnnotationHighlightColor(articleId: String, id: String, color: String) {
        require(ReaderHighlightColor.isSupported(color)) { "Cor de destaque inválida." }
        database.withTransaction {
            val old = annotationDao.get(articleId, id) ?: return@withTransaction
            if (old.deleted || old.quote.isBlank() || old.highlightColor == color) return@withTransaction
            val updated = old.copy(highlightColor = color)
            annotationDao.put(updated)
            currentSyncAccount()?.let {
                enqueueSync(it, articleId, mapOf(ANNOTATION_PREFIX + id to updated.syncValue()))
            }
        }
    }

    suspend fun deleteAnnotation(articleId: String, id: String) {
        database.withTransaction {
            val old = annotationDao.get(articleId, id) ?: return@withTransaction
            annotationDao.put(old.copy(deleted = true, quote = "", note = "", block = null))
            currentSyncAccount()?.let { enqueueSync(it, articleId, mapOf(ANNOTATION_PREFIX + id to null)) }
        }
    }

    /** Remove only highlight records, atomically, preserving notes and Drive tombstones. */
    suspend fun deleteHighlights(articleId: String, ids: List<String>) {
        database.withTransaction {
            val changes = mutableMapOf<String, String?>()
            for (id in ids.distinct()) {
                val old = annotationDao.get(articleId, id) ?: continue
                if (old.deleted || old.note.isNotBlank()) continue
                annotationDao.put(old.copy(deleted = true, quote = "", note = "", block = null))
                changes[ANNOTATION_PREFIX + id] = null
            }
            if (changes.isNotEmpty()) currentSyncAccount()?.let { enqueueSync(it, articleId, changes) }
        }
    }

    /** One-time migration from the old local notes, with deterministic IDs so retries are safe.
     * Keep the old preferences intact; mark only after the Room transaction commits.
     */
    suspend fun migrateLegacyNotes(articleId: String) = withContext(Dispatchers.IO) {
        if (migratedNotes.getBoolean(articleId, false)) return@withContext
        val raw = legacyNotes.getString(articleId, null)
        if (raw != null) {
            val values = runCatching { JSONArray(raw) }.getOrNull() ?: return@withContext
            database.withTransaction {
                if (dao.getArticle(articleId) == null) return@withTransaction
                val changes = linkedMapOf<String, String?>()
                for (index in 0 until values.length()) {
                    val note = values.getString(index).take(12000)
                    if (note.isBlank()) continue
                    val id = UUID.nameUUIDFromBytes("$articleId:legacy:$index".toByteArray(Charsets.UTF_8)).toString()
                    if (annotationDao.get(articleId, id) == null) {
                        val annotation = ReaderAnnotationEntity(articleId, id, "", note, null, System.currentTimeMillis())
                        annotationDao.put(annotation)
                        changes[ANNOTATION_PREFIX + id] = annotation.syncValue()
                    }
                }
                currentSyncAccount()?.let { enqueueSync(it, articleId, changes) }
            }
        }
        migratedNotes.edit().putBoolean(articleId, true).apply()
    }

    private fun isValidOrganizationSyncField(
        collectionId: String?, tagId: String?, field: String, raw: String?,
    ): Boolean {
        if (field.isBlank() || field.length > 128) return false
        if (field == "deleted") return raw == "true"
        if (collectionId != null) {
            return when (field) {
                COLLECTION_RECORD_FIELD -> decodeCollection(collectionId, raw) != null
                "deleted" -> raw == "true"
                else -> false
            }
        }
        if (tagId != null) {
            return when (field) {
                TAG_RECORD_FIELD -> decodeTag(tagId, raw) != null
                "deleted" -> raw == "true"
                else -> false
            }
        }
        if (field == COLLECTION_RECORD_FIELD || field == TAG_RECORD_FIELD) return false
        if (field.startsWith(COLLECTION_MEMBERSHIP_PREFIX)) {
            return collectionIdFromMembershipField(field) != null && (raw == "true" || raw == null)
        }
        if (field.startsWith(TAG_MEMBERSHIP_PREFIX)) {
            return tagIdFromMembershipField(field) != null && (raw == "true" || raw == null)
        }
        return true
    }

    private suspend fun applyRemoteCollection(
        accountId: String, collectionId: String, stamps: Map<String, SyncFieldStamp>,
    ) {
        val existing = organizationDao.getCollection(collectionId)
        if (stamps["deleted"]?.value == "true") {
            existing?.let { organizationDao.putCollection(it.copy(deleted = true)) }
            organizationDao.markCollectionRelationsDeleted(collectionId)
            return
        }
        // A local deletion made while offline remains authoritative until its
        // tombstone is uploaded; an older remote catalog write cannot revive it.
        if (existing?.deleted == true) return
        val collection = decodeCollection(collectionId, stamps[COLLECTION_RECORD_FIELD]?.value) ?: return
        organizationDao.putCollection(collection)
        var after = ""
        while (true) {
            val page = syncDao.statesForFieldPage(
                accountId, COLLECTION_MEMBERSHIP_PREFIX + collectionId, after, 128,
            )
            if (page.isEmpty()) break
            page.forEach { row ->
                if (dao.getArticle(row.articleId) != null) {
                    val active = row.toSyncFieldStamp().value == "true"
                    organizationDao.putArticleCollection(ArticleCollectionEntity(row.articleId, collectionId, deleted = !active))
                }
            }
            after = page.last().articleId
            if (page.size < 128) break
        }
    }

    private suspend fun applyRemoteTag(accountId: String, tagId: String, stamps: Map<String, SyncFieldStamp>) {
        val existing = organizationDao.getTag(tagId)
        if (stamps["deleted"]?.value == "true") {
            existing?.let { organizationDao.putTag(it.copy(deleted = true)) }
            organizationDao.markTagRelationsDeleted(tagId)
            return
        }
        if (existing?.deleted == true) return
        val tag = decodeTag(tagId, stamps[TAG_RECORD_FIELD]?.value) ?: return
        organizationDao.putTag(tag)
        var after = ""
        while (true) {
            val page = syncDao.statesForFieldPage(accountId, TAG_MEMBERSHIP_PREFIX + tagId, after, 128)
            if (page.isEmpty()) break
            page.forEach { row ->
                if (dao.getArticle(row.articleId) != null) {
                    val active = row.toSyncFieldStamp().value == "true"
                    organizationDao.putArticleTag(ArticleTagEntity(row.articleId, tagId, deleted = !active))
                }
            }
            after = page.last().articleId
            if (page.size < 128) break
        }
    }

    private suspend fun applyRemoteArticleRelations(
        articleId: String, stamps: Map<String, SyncFieldStamp>,
    ) {
        stamps.forEach { (field, stamp) ->
            collectionIdFromMembershipField(field)?.let { id ->
                val collection = organizationDao.getCollection(id)
                if (collection != null && !collection.deleted && (stamp.value == "true" || stamp.value == null)) {
                    organizationDao.putArticleCollection(ArticleCollectionEntity(articleId, id, deleted = stamp.value != "true"))
                }
            }
            tagIdFromMembershipField(field)?.let { id ->
                val tag = organizationDao.getTag(id)
                if (tag != null && !tag.deleted && (stamp.value == "true" || stamp.value == null)) {
                    organizationDao.putArticleTag(ArticleTagEntity(articleId, id, deleted = stamp.value != "true"))
                }
            }
        }
    }

    private suspend fun enqueueSync(accountId: String, articleId: String, fields: Map<String, String?>) {
        if (fields.isEmpty()) return
        database.withTransaction {
            val revision = (syncDao.clock(accountId) ?: 0L) + 1L
            val operationId = UUID.randomUUID().toString()
            val payload = JSONObject().apply { fields.forEach { (key, value) -> put(key, value ?: JSONObject.NULL) } }.toString()
            syncDao.append(SyncOutboxEntity(operationId, accountId, articleId, revision, payload, System.currentTimeMillis()))
            fields.forEach { (field, value) ->
                syncDao.putState(SyncFieldStateEntity(accountId, articleId, field, revision, operationId,
                    value?.let { JSONObject.quote(it) } ?: "null"))
            }
            syncDao.setClock(SyncClockEntity(accountId, revision))
        }
    }

    private suspend fun enqueueCurrentArticleFields(articleId: String, vararg fields: Pair<String, String?>) {
        val account = currentSyncAccount() ?: return
        val changes = fields.filter { it.second != null }.associate { it.first to it.second }
        if (changes.isEmpty()) return
        database.withTransaction { enqueueSync(account, articleId, changes) }
    }

    private fun articleSyncFields(article: ArticleEntity): Map<String, String?> = mapOf(
        "url" to article.url, "title" to article.title, "author" to article.author, "excerpt" to article.excerpt,
        "sourceKind" to article.sourceKind, "primaryMarkdown" to article.primaryMarkdown,
        "primaryProcessor" to article.primaryProcessor, "createdAt" to article.createdAt.toString(),
        "archivedAt" to article.archivedAt?.toString(), "isRead" to article.isRead.toString(),
        "readProgress" to article.readProgress.toString(), "lastOpenedAt" to article.lastOpenedAt?.toString(),
        "isFavorite" to article.isFavorite.toString(),
    )

    private suspend fun applyArticleFields(existing: ArticleEntity?, articleId: String, fields: Map<String, String?>) {
        fun text(name: String, old: String?) = if (name in fields) fields[name] else old
        fun number(name: String, old: Long?) = if (name in fields) fields[name]?.toLongOrNull() else old
        fun flag(name: String, old: Boolean) = fields[name]?.toBooleanStrictOrNull() ?: old
        if (fields["deleted"]?.toBooleanStrictOrNull() == true) {
            dao.deleteArticle(articleId)
            return
        }
        val old = existing ?: ArticleEntity(articleId, null, "Artigo sincronizado", null, null,
            SourceKind.TEXT.storedValue, null, "", null, checkNotNull(number("createdAt", null)))
        dao.upsertArticle(old.copy(
            url = text("url", old.url), title = text("title", old.title) ?: old.title,
            author = text("author", old.author), excerpt = text("excerpt", old.excerpt),
            sourceKind = text("sourceKind", old.sourceKind) ?: old.sourceKind,
            primaryMarkdown = text("primaryMarkdown", old.primaryMarkdown) ?: old.primaryMarkdown,
            primaryProcessor = text("primaryProcessor", old.primaryProcessor),
            createdAt = number("createdAt", old.createdAt) ?: old.createdAt,
            archivedAt = number("archivedAt", old.archivedAt), isRead = flag("isRead", old.isRead),
            isFavorite = flag("isFavorite", old.isFavorite),
            readProgress = com.felipeserver.nous_readitlater.maximumReadProgress(old.readProgress, fields["readProgress"]?.toFloatOrNull() ?: old.readProgress),
            lastOpenedAt = number("lastOpenedAt", old.lastOpenedAt),
        ))
    }

    private suspend fun persistSuccessfulResult(
        articleId: String,
        processor: ArticleProcessor,
        output: ProcessingOutput,
    ) {
        dao.upsertResult(
            ProcessingResultEntity(
                articleId = articleId,
                processorId = processor.id.storedValue,
                processorVersion = processor.version,
                markdown = output.markdown,
                title = output.title,
                author = output.author,
                excerpt = output.excerpt,
                warnings = output.warnings.joinToString("\n"),
                lastError = null,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    private suspend fun persistFailure(articleId: String, processor: ArticleProcessor, message: String) {
        val previous = dao.getResult(articleId, processor.id.storedValue)
        dao.upsertResult(
            ProcessingResultEntity(
                articleId = articleId,
                processorId = processor.id.storedValue,
                processorVersion = processor.version,
                markdown = previous?.markdown,
                title = previous?.title,
                author = previous?.author,
                excerpt = previous?.excerpt,
                warnings = previous?.warnings.orEmpty(),
                lastError = message,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }
}

interface HtmlFetcher {
    suspend fun fetch(url: String): FetchedHtml
}

class HttpHtmlFetcher(
    private val client: OkHttpClient = createClient(),
) : HtmlFetcher {
    override suspend fun fetch(url: String): FetchedHtml = withContext(Dispatchers.IO) {
        var attempt = 1
        while (true) {
            currentCoroutineContext().ensureActive()
            try {
                return@withContext fetchOnce(url)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                val delayMs = CaptureRetryPolicy.delayMillis(failure, attempt) ?: throw failure
                delay(delayMs)
                attempt++
            }
        }
        @Suppress("UNREACHABLE_CODE")
        error("unreachable")
    }

    private suspend fun fetchOnce(url: String): FetchedHtml {
        var current = validatedCaptureUrl(url)
        repeat(MAX_REDIRECTS + 1) { redirectIndex ->
            currentCoroutineContext().ensureActive()
            val request = Request.Builder()
                .url(current)
                .get()
                .header("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.1")
                .header("User-Agent", "Folio/1.0 (Android)")
                .build()
            client.newCall(request).execute().use { response ->
                if (HtmlCaptureDecoding.isRedirect(response.code)) {
                    if (redirectIndex == MAX_REDIRECTS) {
                        throw IllegalStateException("O link redirecionou muitas vezes.")
                    }
                    val location = response.header("Location")
                        ?: throw IllegalStateException("O redirecionamento não informou o destino.")
                    val resolved = response.request.url.resolve(location)
                        ?: throw IllegalArgumentException("O destino do redirecionamento não é HTTP(S) válido.")
                    require(!current.isHttps || resolved.isHttps) {
                        "O redirecionamento não pode rebaixar uma conexão HTTPS para HTTP."
                    }
                    current = validatedCaptureUrl(resolved.toString())
                    return@repeat
                }
                HtmlCaptureDecoding.requireCompleteResponse(
                    response.code, response.header("Content-Range"), response.header("Retry-After"),
                )
                val contentType = response.header("Content-Type").orEmpty()
                if (contentType.isNotBlank() && !contentType.contains("text/html", ignoreCase = true) &&
                    !contentType.contains("application/xhtml+xml", ignoreCase = true)
                ) {
                    throw IllegalArgumentException("O link não aponta para uma página HTML.")
                }
                val body = response.body ?: throw IllegalArgumentException("A página não retornou conteúdo HTML.")
                val declaredLength = body.contentLength()
                if (declaredLength > MAX_HTML_BYTES) {
                    throw IllegalArgumentException("A página é grande demais para salvar.")
                }
                val bytes = body.byteStream().use { readLimited(it, MAX_HTML_BYTES) }
                val html = try {
                    HtmlCaptureDecoding.decode(bytes, contentType)
                } catch (_: CharacterCodingException) {
                    throw IllegalArgumentException("A codificação da página não pôde ser interpretada.")
                }
                currentCoroutineContext().ensureActive()
                return FetchedHtml(html, current.toString())
            }
        }
        throw IllegalStateException("Não foi possível seguir o redirecionamento.")
    }

    private fun validatedCaptureUrl(value: String): HttpUrl {
        val normalized = SharedInputParser.validatedHttpUrl(value)
            ?: throw IllegalArgumentException("O link ou destino do redirecionamento não é HTTP(S) válido.")
        val parsed = normalized.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("O link ou destino do redirecionamento não é HTTP(S) válido.")
        require(parsed.username.isEmpty() && parsed.password.isEmpty()) {
            "O link não pode conter credenciais embutidas."
        }
        return parsed
    }

    private suspend fun readLimited(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) throw IllegalArgumentException("A página é grande demais para salvar.")
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 12_000L
        const val READ_TIMEOUT_MS = 20_000L
        const val CALL_TIMEOUT_MS = 32_000L
        const val MAX_REDIRECTS = 5
        const val MAX_HTML_BYTES = 10 * 1024 * 1024

        fun createClient(): OkHttpClient = OkHttpClient.Builder()
            .dns(PublicNetworkDns())
            .proxy(Proxy.NO_PROXY)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .connectTimeout(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .readTimeout(READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .callTimeout(CALL_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .build()
    }
}

private fun ArticleEntity.toSavedArticle() = SavedArticle(
    id = id,
    url = url,
    title = title,
    author = author,
    excerpt = excerpt,
    sourceKind = if (sourceKind == SourceKind.LINK.storedValue) SourceKind.LINK else SourceKind.TEXT,
    snapshotFile = snapshotFile,
    primaryMarkdown = primaryMarkdown,
    primaryProcessor = primaryProcessor,
    createdAt = createdAt,
    error = error,
    archivedAt = archivedAt,
    isRead = isRead,
    readProgress = readProgress,
    lastOpenedAt = lastOpenedAt,
    isFavorite = isFavorite,
)

private fun SyncFieldStateEntity.toSyncFieldStamp(): SyncFieldStamp = SyncFieldStamp(
    revision = revision,
    operationId = operationId,
    value = if (valueJson == "null") null else JSONObject("{\"value\":$valueJson}").get("value").toString(),
)

private fun ProcessingResultEntity.toSavedResult() = SavedProcessingResult(
    articleId = articleId,
    processorId = processorId,
    processorVersion = processorVersion,
    markdown = markdown,
    title = title,
    author = author,
    excerpt = excerpt,
    warnings = warnings.lineSequence().filter(String::isNotBlank).toList(),
    lastError = lastError,
    updatedAt = updatedAt,
)
