package com.felipeserver.nous_readitlater.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import java.io.IOException
import java.net.ProtocolException
import javax.net.ssl.SSLException

/**
 * Local operation journal. A completed row retains only its operation ID and
 * result, never the original retry payload. WorkManager will carry IDs only.
 */
@Entity(tableName = "capture_queue", indices = [Index(value = ["status", "createdAt"])])
data class CaptureQueueEntry(
    @PrimaryKey val id: String,
    val payload: String?,
    val status: String,
    val createdAt: Long,
    val attempts: Int = 0,
    val lease: String? = null,
    val articleId: String? = null,
    @ColumnInfo(defaultValue = "0") val selectedText: Boolean = false,
    val failureCode: String? = null,
)

/** Bounded projection for the settings list, never loads full article payloads. */
data class CaptureQueueSummary(
    val id: String,
    val preview: String,
    val status: String,
    val attempts: Int,
    val failureCode: String? = null,
)

@Dao
interface CaptureQueueDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: CaptureQueueEntry): Long

    // Room executes a list insertion in one transaction.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBatch(entries: List<CaptureQueueEntry>): List<Long>

    @Query("SELECT * FROM capture_queue WHERE id = :id")
    suspend fun get(id: String): CaptureQueueEntry?

    @Query("SELECT * FROM capture_queue WHERE id = :id")
    fun observe(id: String): Flow<CaptureQueueEntry?>

    @Query("SELECT COUNT(*) FROM capture_queue WHERE status = 'failed'")
    suspend fun failedCount(): Int

    @Query("SELECT COUNT(*) FROM capture_queue WHERE status IN ('pending', 'running', 'downloading', 'extracting', 'persisting', 'failed')")
    fun observeOutstandingCount(): Flow<Int>

    @Query("SELECT id, substr(COALESCE(payload, ''), 1, 160) AS preview, status, attempts, failureCode FROM capture_queue WHERE status IN ('pending', 'running', 'downloading', 'extracting', 'persisting', 'failed') ORDER BY CASE WHEN status = 'failed' THEN 0 ELSE 1 END, createdAt, id LIMIT :limit OFFSET :offset")
    fun observeOutstanding(limit: Int, offset: Int): Flow<List<CaptureQueueSummary>>

    @Query("SELECT id FROM capture_queue WHERE status IN ('pending', 'running', 'downloading', 'extracting', 'persisting') ORDER BY createdAt, id LIMIT :limit")
    suspend fun recoverableIds(limit: Int): List<String>

    @Query("SELECT id FROM capture_queue WHERE status IN ('pending', 'running', 'downloading', 'extracting', 'persisting') AND id > :after ORDER BY id LIMIT :limit")
    suspend fun recoverableIdsAfter(after: String, limit: Int): List<String>

    @Query("UPDATE capture_queue SET status = 'running', lease = :lease, attempts = attempts + 1, failureCode = NULL WHERE id = :id AND status IN ('pending', 'running', 'downloading', 'extracting', 'persisting') AND payload IS NOT NULL")
    suspend fun begin(id: String, lease: String): Int

    @Query("UPDATE capture_queue SET status = :stage WHERE id = :id AND status IN ('running', 'downloading', 'extracting', 'persisting') AND lease = :lease AND :stage IN ('downloading', 'extracting', 'persisting')")
    suspend fun advance(id: String, lease: String, stage: String): Int

    @Query("UPDATE capture_queue SET status = 'saved', articleId = :articleId, payload = NULL, lease = NULL, failureCode = NULL WHERE id = :id AND status IN ('running', 'downloading', 'extracting', 'persisting') AND lease = :lease")
    suspend fun complete(id: String, lease: String, articleId: String): Int

    @Query("UPDATE capture_queue SET status = 'failed', lease = NULL, failureCode = :failureCode WHERE id = :id AND status IN ('running', 'downloading', 'extracting', 'persisting') AND lease = :lease")
    suspend fun fail(id: String, lease: String, failureCode: String? = null): Int

    @Query("UPDATE capture_queue SET status = 'pending', lease = NULL, failureCode = NULL WHERE id = :id AND status IN ('running', 'downloading', 'extracting', 'persisting') AND lease = :lease")
    suspend fun interrupt(id: String, lease: String): Int

    @Query("UPDATE capture_queue SET status = 'pending', lease = NULL, attempts = 0, failureCode = NULL WHERE id = :id AND status = 'failed' AND payload IS NOT NULL")
    suspend fun retry(id: String): Int

    @Query("UPDATE capture_queue SET status = 'cancelled', payload = NULL, lease = NULL, failureCode = NULL WHERE id = :id AND status IN ('pending', 'running', 'downloading', 'extracting', 'persisting', 'failed')")
    suspend fun cancel(id: String): Int
}

/** Only stable local diagnostics; never persist exception messages or site content. */
internal enum class CaptureFailureCode(val storedValue: String) {
    EmptyBody("empty_body"),
    BrowserRequired("browser_required"),
    AccessRequired("access_required");

    companion object {
        fun fromStored(value: String?): CaptureFailureCode? = entries.firstOrNull { it.storedValue == value }

        fun fromFailure(failure: Exception): CaptureFailureCode? = when (failure) {
            is com.felipeserver.nous_readitlater.processing.CaptureRejectedException -> when (failure.reason) {
                com.felipeserver.nous_readitlater.processing.CaptureRejection.EmptyBody -> EmptyBody
                com.felipeserver.nous_readitlater.processing.CaptureRejection.BrowserRequired -> BrowserRequired
                com.felipeserver.nous_readitlater.processing.CaptureRejection.AccessRequired -> AccessRequired
            }
            is CaptureHttpException -> if (failure.status in setOf(401, 403)) AccessRequired else null
            else -> null
        }
    }
}

internal object CaptureBatch {
    const val MAX_LINKS = 20
    const val MAX_BYTES = 64 * 1024

    fun urls(raw: String): List<String> {
        require(raw.toByteArray(Charsets.UTF_8).size <= MAX_BYTES) { "O lote excede 64 KiB." }
        val lines = raw.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        require(lines.size in 1..MAX_LINKS) { "Informe de 1 a 20 links, um por linha." }
        return lines.mapIndexed { index, line ->
            val normalized = SharedInputParser.validatedHttpUrl(line)
            require(normalized != null && !line.any(Char::isWhitespace) &&
                SharedInputParser.parse(line)?.url == normalized) {
                "Link inválido na posição ${index + 1}. Use URLs HTTP(S) sem credenciais."
            }
            normalized
        }.distinct()
    }

    fun itemId(batchId: String, url: String): String =
        UUID.nameUUIDFromBytes("folio-capture-batch:$batchId:$url".toByteArray(Charsets.UTF_8)).toString()
}

internal class CaptureQueue(private val dao: CaptureQueueDao) {
    // Keep each journal row safely below the Android CursorWindow limit.
    // Reject oversized payloads explicitly; the existing direct capture path is unchanged.
    suspend fun enqueue(raw: String, id: String = UUID.randomUUID().toString(), selectedText: Boolean = false): String {
        require(raw.length <= 1_000_000 && raw.toByteArray(Charsets.UTF_8).size <= 512 * 1024) {
            "Conteúdo excede o limite da fila de captura."
        }
        require(if (selectedText) raw.isNotBlank() else SharedInputParser.parse(raw) != null) { "O compartilhamento está vazio." }
        if (selectedText) require(raw.length <= 512 * 1024) { "O texto selecionado excede o limite." }
        require(UUID.fromString(id).toString() == id) { "Identificador de captura inválido." }
        dao.insert(CaptureQueueEntry(id, raw, "pending", System.currentTimeMillis(), selectedText = selectedText))
        return id
    }

    suspend fun enqueueBatch(raw: String, batchId: String): List<String> {
        require(UUID.fromString(batchId).toString() == batchId) { "Identificador de lote inválido." }
        val urls = CaptureBatch.urls(raw)
        val now = System.currentTimeMillis()
        val entries = urls.map { url ->
            CaptureQueueEntry(CaptureBatch.itemId(batchId, url), url, "pending", now)
        }
        dao.insertBatch(entries)
        return entries.map { it.id }
    }

}

internal enum class CaptureStage(val status: String, val label: String) {
    Waiting("pending", "Aguardando processamento"),
    Starting("running", "Preparando captura"),
    Downloading("downloading", "Baixando artigo"),
    Extracting("extracting", "Preparando leitura"),
    Persisting("persisting", "Salvando conteúdo");

    companion object {
        fun fromStatus(status: String?): CaptureStage? = entries.firstOrNull { it.status == status }
    }
}

internal data class CaptureLease(val id: String, val token: String)

internal class CaptureLeaseLost : IllegalStateException("Capture no longer owns the queue item")


/** WorkManager's exponential backoff starts at 30 s. Do not retry permanent
 * failures or shorten a server's Retry-After. Longer/date-form headers are
 * left for manual retry until persistent per-item deadlines are implemented.
 */
internal object CaptureQueueRetry {
    const val MAX_ATTEMPTS = 4
    const val BACKOFF_SECONDS = 30L
    private val transientHttp = setOf(408, 429, 500, 502, 503, 504)

    fun shouldRetry(failure: Exception, attempt: Int): Boolean {
        if (attempt !in 1 until MAX_ATTEMPTS) return false
        if (failure is SSLException || failure is ProtocolException) return false
        if (failure is CaptureHttpException) {
            if (failure.status !in transientHttp) return false
            val header = failure.retryAfter?.trim()?.takeIf { it.isNotEmpty() }
            if (header != null && header.toLongOrNull()?.let { it in 0L..BACKOFF_SECONDS } != true) return false
        }
        return failure is IOException
    }
}
