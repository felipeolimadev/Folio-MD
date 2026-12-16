package com.felipeserver.nous_readitlater.sync

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.felipeserver.nous_readitlater.data.ArticleEntity
import org.json.JSONArray

/** Local journal only. No body operation or clock is allocated for media. */
@Entity(
    tableName = "late_media_outbox",
    foreignKeys = [ForeignKey(entity = ArticleEntity::class, parentColumns = ["id"],
        childColumns = ["articleId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["articleId"]), Index(value = ["accountId", "id"])],
)
data class LateMediaOutboxEntry(
    @PrimaryKey val id: String,
    val accountId: String,
    val articleId: String,
    val bodyRevision: Long,
    val bodyOperationId: String,
    val reference: String,
    val mime: String,
    val imageHash: String,
)

@Dao
interface LateMediaOutboxDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: LateMediaOutboxEntry): Long

    @Query("SELECT * FROM late_media_outbox WHERE accountId = :accountId AND id > :after ORDER BY id LIMIT :limit")
    suspend fun page(accountId: String, after: String, limit: Int): List<LateMediaOutboxEntry>

    @Query("DELETE FROM late_media_outbox WHERE accountId = :accountId AND articleId = :articleId AND (bodyOperationId != :bodyOperationId OR bodyRevision != :bodyRevision)")
    suspend fun discardSuperseded(accountId: String, articleId: String, bodyOperationId: String, bodyRevision: Long): Int
}

/** Hash a structured identity instead of using delimiter concatenation. */
internal fun lateMediaEntry(
    accountId: String, articleId: String, revision: Long, operationId: String, image: SyncLocalImage,
): LateMediaOutboxEntry {
    val imageHash = DriveV2Codec.hash(image.bytes)
    val identity = JSONArray(listOf(accountId, articleId, revision, operationId,
        image.originalRef, image.mimeType, imageHash)).toString().encodeToByteArray()
    return LateMediaOutboxEntry(DriveV2Codec.hash(identity), accountId, articleId,
        revision, operationId, image.originalRef, image.mimeType, imageHash)
}
