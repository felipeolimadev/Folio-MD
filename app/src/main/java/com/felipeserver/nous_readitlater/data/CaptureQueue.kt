package com.felipeserver.nous_readitlater.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID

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
)

@Dao
interface CaptureQueueDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: CaptureQueueEntry): Long

    @Query("SELECT * FROM capture_queue WHERE id = :id")
    suspend fun get(id: String): CaptureQueueEntry?

    @Query("SELECT * FROM capture_queue WHERE id = :id")
    fun observe(id: String): Flow<CaptureQueueEntry?>

    @Query("SELECT id FROM capture_queue WHERE status IN ('pending', 'running') ORDER BY createdAt, id LIMIT :limit")
    suspend fun recoverableIds(limit: Int): List<String>

    @Query("UPDATE capture_queue SET status = 'running', lease = :lease, attempts = attempts + 1 WHERE id = :id AND status IN ('pending', 'running') AND payload IS NOT NULL")
    suspend fun begin(id: String, lease: String): Int

    @Query("UPDATE capture_queue SET status = 'saved', articleId = :articleId, payload = NULL, lease = NULL WHERE id = :id AND status = 'running' AND lease = :lease")
    suspend fun complete(id: String, lease: String, articleId: String): Int

    @Query("UPDATE capture_queue SET status = 'failed', lease = NULL WHERE id = :id AND status = 'running' AND lease = :lease")
    suspend fun fail(id: String, lease: String): Int

    @Query("UPDATE capture_queue SET status = 'pending', lease = NULL WHERE id = :id AND status = 'running' AND lease = :lease")
    suspend fun interrupt(id: String, lease: String): Int

    @Query("UPDATE capture_queue SET status = 'pending', lease = NULL WHERE id = :id AND status = 'failed' AND payload IS NOT NULL")
    suspend fun retry(id: String): Int

    @Query("UPDATE capture_queue SET status = 'cancelled', payload = NULL, lease = NULL WHERE id = :id AND status IN ('pending', 'running', 'failed')")
    suspend fun cancel(id: String): Int
}

internal class CaptureQueue(private val dao: CaptureQueueDao) {
    // Keep each journal row safely below the Android CursorWindow limit.
    // Reject oversized payloads explicitly; the existing direct capture path is unchanged.
    suspend fun enqueue(raw: String, id: String = UUID.randomUUID().toString()): String {
        require(raw.length <= 1_000_000 && raw.toByteArray(Charsets.UTF_8).size <= 512 * 1024) {
            "Conteúdo excede o limite da fila de captura."
        }
        require(SharedInputParser.parse(raw) != null) { "O compartilhamento está vazio." }
        require(UUID.fromString(id).toString() == id) { "Identificador de captura inválido." }
        dao.insert(CaptureQueueEntry(id, raw, "pending", System.currentTimeMillis()))
        return id
    }
}

internal data class CaptureLease(val id: String, val token: String)

internal class CaptureLeaseLost : IllegalStateException("Capture no longer owns the queue item")
