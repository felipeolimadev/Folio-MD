package com.felipeserver.nous_readitlater.data

import android.content.Context
import com.felipeserver.nous_readitlater.sync.OfflineMediaJob
import com.felipeserver.nous_readitlater.sync.OfflineMediaDao
import com.felipeserver.nous_readitlater.sync.LateMediaOutboxEntry
import com.felipeserver.nous_readitlater.sync.LateMediaOutboxDao
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "articles", indices = [Index(value = ["sourceKind", "url", "createdAt"]), Index("snapshotFile")])
data class ArticleEntity(
    @PrimaryKey val id: String,
    val url: String?,
    val title: String,
    val author: String?,
    val excerpt: String?,
    val sourceKind: String,
    val snapshotFile: String?,
    val primaryMarkdown: String,
    val primaryProcessor: String?,
    val createdAt: Long,
    val error: String? = null,
    val archivedAt: Long? = null,
    val isRead: Boolean = false,
    val readProgress: Float = 0f,
    val lastOpenedAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val contentRevision: Long = 0L,
    @ColumnInfo(defaultValue = "0") val isFavorite: Boolean = false,
)

@Entity(
    tableName = "processing_results",
    primaryKeys = ["articleId", "processorId"],
    foreignKeys = [
        ForeignKey(
            entity = ArticleEntity::class,
            parentColumns = ["id"],
            childColumns = ["articleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("articleId")],
)
data class ProcessingResultEntity(
    val articleId: String,
    val processorId: String,
    val processorVersion: String,
    val markdown: String?,
    val title: String?,
    val author: String?,
    val excerpt: String?,
    val warnings: String,
    val lastError: String?,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "0") val mutationRevision: Long = 0L,
)

@Entity(
    tableName = "reader_annotations",
    primaryKeys = ["articleId", "id"],
    foreignKeys = [ForeignKey(entity = ArticleEntity::class, parentColumns = ["id"], childColumns = ["articleId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("articleId")],
)
data class ReaderAnnotationEntity(
    val articleId: String,
    val id: String,
    val quote: String,
    val note: String,
    val block: Int?,
    val createdAt: Long,
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "'amber'") val highlightColor: String = ReaderHighlightColor.DEFAULT,
)

@Dao
interface ReaderAnnotationDao {
    @Query("SELECT * FROM reader_annotations WHERE articleId = :articleId AND deleted = 0 ORDER BY createdAt DESC")
    fun observe(articleId: String): Flow<List<ReaderAnnotationEntity>>
    @Query("SELECT * FROM reader_annotations WHERE deleted = 0 ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ReaderAnnotationEntity>>
    @Query("SELECT * FROM reader_annotations WHERE articleId = :articleId")
    suspend fun all(articleId: String): List<ReaderAnnotationEntity>
    @Query("SELECT * FROM reader_annotations WHERE articleId = :articleId AND id = :id LIMIT 1")
    suspend fun get(articleId: String, id: String): ReaderAnnotationEntity?
    @Upsert suspend fun put(annotation: ReaderAnnotationEntity)
}

@Entity(tableName = "folio_collections", indices = [Index("normalizedName")])
data class FolioCollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val normalizedName: String,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "0") val deleted: Boolean = false,
)

@Entity(tableName = "folio_tags", indices = [Index("normalizedName")])
data class FolioTagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val normalizedName: String,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "0") val deleted: Boolean = false,
)

@Entity(
    tableName = "article_collections",
    primaryKeys = ["articleId", "collectionId"],
    foreignKeys = [
        ForeignKey(entity = ArticleEntity::class, parentColumns = ["id"], childColumns = ["articleId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = FolioCollectionEntity::class, parentColumns = ["id"], childColumns = ["collectionId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["collectionId", "articleId"])],
)
data class ArticleCollectionEntity(
    val articleId: String,
    val collectionId: String,
    @ColumnInfo(defaultValue = "0") val deleted: Boolean = false,
)

@Entity(
    tableName = "article_tags",
    primaryKeys = ["articleId", "tagId"],
    foreignKeys = [
        ForeignKey(entity = ArticleEntity::class, parentColumns = ["id"], childColumns = ["articleId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = FolioTagEntity::class, parentColumns = ["id"], childColumns = ["tagId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["tagId", "articleId"])],
)
data class ArticleTagEntity(
    val articleId: String,
    val tagId: String,
    @ColumnInfo(defaultValue = "0") val deleted: Boolean = false,
)

@Dao
interface OrganizationDao {
    @Query("SELECT * FROM folio_collections WHERE deleted = 0 ORDER BY normalizedName, id")
    fun observeCollections(): Flow<List<FolioCollectionEntity>>

    @Query("SELECT * FROM folio_collections ORDER BY createdAt, id")
    suspend fun allCollections(): List<FolioCollectionEntity>

    @Query("SELECT * FROM folio_collections WHERE id = :id LIMIT 1")
    suspend fun getCollection(id: String): FolioCollectionEntity?

    @Query("SELECT * FROM folio_collections WHERE normalizedName = :name AND deleted = 0 ORDER BY createdAt, id LIMIT 1")
    suspend fun findActiveCollection(name: String): FolioCollectionEntity?

    @Upsert
    suspend fun putCollection(collection: FolioCollectionEntity)

    @Query("SELECT c.* FROM folio_collections c INNER JOIN article_collections ac ON ac.collectionId = c.id WHERE ac.articleId = :articleId AND ac.deleted = 0 AND c.deleted = 0 ORDER BY c.normalizedName, c.id")
    fun observeArticleCollections(articleId: String): Flow<List<FolioCollectionEntity>>

    @Query("""
        SELECT a.* FROM articles a
        INNER JOIN article_collections ac ON ac.articleId = a.id
        INNER JOIN folio_collections c ON c.id = ac.collectionId
        WHERE ac.collectionId = :collectionId AND ac.deleted = 0 AND c.deleted = 0
        ORDER BY a.createdAt DESC, a.id
    """)
    fun observeCollectionArticles(collectionId: String): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM article_collections WHERE articleId = :articleId")
    suspend fun collectionRelationsForArticle(articleId: String): List<ArticleCollectionEntity>

    @Query("SELECT * FROM article_collections WHERE collectionId = :collectionId")
    suspend fun collectionRelationsForCollection(collectionId: String): List<ArticleCollectionEntity>

    @Query("SELECT articleId FROM article_collections WHERE collectionId = :collectionId AND deleted = 0 AND articleId > :after ORDER BY articleId LIMIT :limit")
    suspend fun activeCollectionArticleIdsPage(collectionId: String, after: String, limit: Int): List<String>

    @Query("UPDATE article_collections SET deleted = 1 WHERE collectionId = :collectionId AND deleted = 0")
    suspend fun markCollectionRelationsDeleted(collectionId: String)

    @Query("SELECT * FROM article_collections WHERE articleId = :articleId AND collectionId = :collectionId LIMIT 1")
    suspend fun getArticleCollection(articleId: String, collectionId: String): ArticleCollectionEntity?

    @Upsert
    suspend fun putArticleCollection(relation: ArticleCollectionEntity)

    @Query("SELECT * FROM folio_tags WHERE deleted = 0 ORDER BY normalizedName, id")
    fun observeTags(): Flow<List<FolioTagEntity>>

    @Query("SELECT * FROM folio_tags ORDER BY createdAt, id")
    suspend fun allTags(): List<FolioTagEntity>

    @Query("SELECT * FROM folio_tags WHERE id = :id LIMIT 1")
    suspend fun getTag(id: String): FolioTagEntity?

    @Query("SELECT * FROM folio_tags WHERE normalizedName = :name AND deleted = 0 ORDER BY createdAt, id LIMIT 1")
    suspend fun findActiveTag(name: String): FolioTagEntity?

    @Upsert
    suspend fun putTag(tag: FolioTagEntity)

    @Query("SELECT t.* FROM folio_tags t INNER JOIN article_tags at ON at.tagId = t.id WHERE at.articleId = :articleId AND at.deleted = 0 AND t.deleted = 0 ORDER BY t.normalizedName, t.id")
    fun observeArticleTags(articleId: String): Flow<List<FolioTagEntity>>

    @Query("""
        SELECT a.* FROM articles a
        INNER JOIN article_tags at ON at.articleId = a.id
        INNER JOIN folio_tags t ON t.id = at.tagId
        WHERE at.tagId = :tagId AND at.deleted = 0 AND t.deleted = 0
        ORDER BY a.createdAt DESC, a.id
    """)
    fun observeTagArticles(tagId: String): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM article_tags WHERE articleId = :articleId")
    suspend fun tagRelationsForArticle(articleId: String): List<ArticleTagEntity>

    @Query("SELECT * FROM article_tags WHERE tagId = :tagId")
    suspend fun tagRelationsForTag(tagId: String): List<ArticleTagEntity>

    @Query("SELECT articleId FROM article_tags WHERE tagId = :tagId AND deleted = 0 AND articleId > :after ORDER BY articleId LIMIT :limit")
    suspend fun activeTagArticleIdsPage(tagId: String, after: String, limit: Int): List<String>

    @Query("UPDATE article_tags SET deleted = 1 WHERE tagId = :tagId AND deleted = 0")
    suspend fun markTagRelationsDeleted(tagId: String)

    @Query("SELECT * FROM article_tags WHERE articleId = :articleId AND tagId = :tagId LIMIT 1")
    suspend fun getArticleTag(articleId: String, tagId: String): ArticleTagEntity?

    @Upsert
    suspend fun putArticleTag(relation: ArticleTagEntity)
}

@Dao
interface ArticleDao {
    @Query("SELECT * FROM articles ORDER BY createdAt DESC")
    fun observeArticles(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles ORDER BY createdAt DESC")
    suspend fun allArticles(): List<ArticleEntity>

    /** Exact URL reuse; preserve query strings and fragments rather than merging different pages. */
    @Query("SELECT id FROM articles WHERE sourceKind = 'link' AND url = :url AND length(trim(primaryMarkdown)) > 0 ORDER BY createdAt DESC LIMIT 1")
    suspend fun findExactCapturedLinkId(url: String): String?

    // Only the origin is case-insensitive; path/query/fragment compare exactly.
    // Project ID only to avoid materializing other articles in the fallback scan.
    @Query("""
        SELECT id FROM articles WHERE sourceKind = 'link'
        AND url COLLATE NOCASE IN (:origin || :suffix, :alternateOrigin || :suffix)
        AND (
            (substr(url, 1, length(:origin)) COLLATE NOCASE = :origin AND substr(url, length(:origin) + 1) = :suffix)
            OR (substr(url, 1, length(:alternateOrigin)) COLLATE NOCASE = :alternateOrigin AND substr(url, length(:alternateOrigin) + 1) = :suffix)
        )
        AND length(trim(primaryMarkdown)) > 0
        ORDER BY createdAt DESC, id LIMIT 1
    """)
    suspend fun findEquivalentCapturedLinkId(origin: String, alternateOrigin: String, suffix: String): String?


    @Query("SELECT * FROM articles WHERE id = :articleId LIMIT 1")
    fun observeArticle(articleId: String): Flow<ArticleEntity?>

    @Query("SELECT DISTINCT snapshotFile FROM articles WHERE snapshotFile IN (:names)")
    suspend fun referencedSnapshotNames(names: List<String>): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM articles WHERE snapshotFile = :name)")
    suspend fun hasSnapshot(name: String): Boolean

    @Query("SELECT id FROM articles")
    suspend fun mediaArticleIds(): List<String>

    @Query("SELECT * FROM articles WHERE id = :articleId LIMIT 1")
    suspend fun getArticle(articleId: String): ArticleEntity?

    @Query("SELECT * FROM processing_results WHERE articleId = :articleId ORDER BY processorId")
    fun observeResults(articleId: String): Flow<List<ProcessingResultEntity>>

    @Query("SELECT * FROM processing_results WHERE articleId = :articleId AND processorId = :processorId LIMIT 1")
    suspend fun getResult(articleId: String, processorId: String): ProcessingResultEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertArticle(article: ArticleEntity): Long

    @Query("""
        UPDATE articles SET
            contentRevision = contentRevision + CASE WHEN
                url IS NOT :url OR title IS NOT :title OR author IS NOT :author OR
                excerpt IS NOT :excerpt OR sourceKind IS NOT :sourceKind OR createdAt IS NOT :createdAt OR
                snapshotFile IS NOT :snapshotFile OR primaryMarkdown IS NOT :primaryMarkdown OR
                primaryProcessor IS NOT :primaryProcessor OR error IS NOT :error
            THEN 1 ELSE 0 END,
            url = :url, title = :title, author = :author, excerpt = :excerpt,
            sourceKind = :sourceKind, snapshotFile = :snapshotFile,
            primaryMarkdown = :primaryMarkdown, primaryProcessor = :primaryProcessor,
            createdAt = :createdAt, error = :error, archivedAt = :archivedAt,
            isRead = :isRead, readProgress = :readProgress, lastOpenedAt = :lastOpenedAt,
            isFavorite = :isFavorite
        WHERE id = :id
    """)
    suspend fun updateArticle(
        id: String, url: String?, title: String, author: String?, excerpt: String?,
        sourceKind: String, snapshotFile: String?, primaryMarkdown: String, primaryProcessor: String?,
        createdAt: Long, error: String?, archivedAt: Long?, isRead: Boolean,
        readProgress: Float, lastOpenedAt: Long?, isFavorite: Boolean,
    ): Int

    @Transaction
    suspend fun upsertArticle(article: ArticleEntity) {
        val updated = updateArticle(
            article.id, article.url, article.title, article.author, article.excerpt,
            article.sourceKind, article.snapshotFile, article.primaryMarkdown, article.primaryProcessor,
            article.createdAt, article.error, article.archivedAt, article.isRead,
            article.readProgress, article.lastOpenedAt, article.isFavorite,
        )
        if (updated == 0) {
            check(insertArticle(article.copy(contentRevision = 0L)) != -1L) {
                "Não foi possível inserir o artigo."
            }
        }
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertResult(result: ProcessingResultEntity): Long

    @Query("""
        UPDATE processing_results SET
            mutationRevision = mutationRevision + CASE WHEN
                processorVersion IS NOT :processorVersion OR markdown IS NOT :markdown OR
                title IS NOT :title OR author IS NOT :author OR excerpt IS NOT :excerpt OR
                warnings IS NOT :warnings OR lastError IS NOT :lastError OR updatedAt IS NOT :updatedAt
            THEN 1 ELSE 0 END,
            processorVersion = :processorVersion, markdown = :markdown, title = :title,
            author = :author, excerpt = :excerpt, warnings = :warnings,
            lastError = :lastError, updatedAt = :updatedAt
        WHERE articleId = :articleId AND processorId = :processorId
    """)
    suspend fun updateResult(
        articleId: String, processorId: String, processorVersion: String, markdown: String?,
        title: String?, author: String?, excerpt: String?, warnings: String, lastError: String?,
        updatedAt: Long,
    ): Int

    @Transaction
    suspend fun upsertResult(result: ProcessingResultEntity) {
        val updated = updateResult(
            result.articleId, result.processorId, result.processorVersion, result.markdown,
            result.title, result.author, result.excerpt, result.warnings, result.lastError, result.updatedAt,
        )
        if (updated == 0) {
            check(insertResult(result.copy(mutationRevision = 0L)) != -1L) {
                "Não foi possível inserir o resultado do processador."
            }
        }
    }

    @Query("""
        UPDATE articles SET
            contentRevision = contentRevision + CASE WHEN
                primaryMarkdown IS NOT :markdown OR primaryProcessor IS NOT :processorId OR error IS NOT NULL
            THEN 1 ELSE 0 END,
            primaryMarkdown = :markdown, primaryProcessor = :processorId, error = NULL
        WHERE id = :articleId
    """)
    suspend fun selectPrimary(articleId: String, processorId: String, markdown: String)

    @Query("""
        UPDATE articles SET
            contentRevision = contentRevision + CASE WHEN
                title IS NOT (CASE WHEN :title IS NULL OR :title = '' THEN title ELSE :title END) OR
                author IS NOT COALESCE(:author, author) OR
                excerpt IS NOT COALESCE(:excerpt, excerpt) OR error IS NOT :error
            THEN 1 ELSE 0 END,
            title = CASE WHEN :title IS NULL OR :title = '' THEN title ELSE :title END,
            author = COALESCE(:author, author), excerpt = COALESCE(:excerpt, excerpt), error = :error
        WHERE id = :articleId
    """)
    suspend fun updateMetadata(articleId: String, title: String?, author: String?, excerpt: String?, error: String?)

    @Query("UPDATE articles SET archivedAt = :archivedAt WHERE id = :articleId")
    suspend fun archiveArticle(articleId: String, archivedAt: Long)

    @Query("UPDATE articles SET archivedAt = NULL WHERE id = :articleId")
    suspend fun restoreArticle(articleId: String)

    @Query("UPDATE articles SET isRead = :isRead WHERE id = :articleId")
    suspend fun setRead(articleId: String, isRead: Boolean)

    @Query("UPDATE articles SET isFavorite = :isFavorite WHERE id = :articleId")
    suspend fun setFavorite(articleId: String, isFavorite: Boolean)

    @Query("UPDATE articles SET readProgress = MAX(readProgress, :progress), lastOpenedAt = COALESCE(:openedAt, lastOpenedAt) WHERE id = :articleId")
    suspend fun setReadingProgress(articleId: String, progress: Float, openedAt: Long?)

    @Query("DELETE FROM articles WHERE id = :articleId")
    suspend fun deleteArticle(articleId: String)
}

@Entity(tableName = "sync_outbox", indices = [Index(value = ["accountId", "revision"]), Index(value = ["accountId", "articleId"])])
data class SyncOutboxEntity(
    @PrimaryKey val operationId: String,
    val accountId: String,
    val articleId: String,
    val revision: Long,
    val fieldsJson: String,
    val createdAt: Long,
)

@Entity(
    tableName = "sync_field_state",
    primaryKeys = ["accountId", "articleId", "field"],
    indices = [Index(value = ["accountId", "field", "articleId"])],
)
data class SyncFieldStateEntity(
    val accountId: String,
    val articleId: String,
    val field: String,
    val revision: Long,
    val operationId: String,
    val valueJson: String,
)

@Entity(tableName = "sync_clock")
data class SyncClockEntity(@androidx.room.PrimaryKey val accountId: String, val revision: Long)

@Dao
interface SyncDao {
    @Query("SELECT * FROM sync_outbox WHERE accountId = :accountId ORDER BY revision, operationId LIMIT :limit")
    suspend fun pending(accountId: String, limit: Int = Int.MAX_VALUE): List<SyncOutboxEntity>

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE accountId = :accountId")
    fun observePendingCount(accountId: String): Flow<Int>

    @Query("SELECT MAX(revision) FROM sync_outbox WHERE accountId = :accountId")
    fun observeNewestPendingRevision(accountId: String): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun append(change: SyncOutboxEntity)

    @Query("DELETE FROM sync_outbox WHERE accountId = :accountId AND operationId IN (:operationIds)")
    suspend fun acknowledge(accountId: String, operationIds: List<String>)

    @Query("SELECT revision FROM sync_clock WHERE accountId = :accountId")
    suspend fun clock(accountId: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setClock(clock: SyncClockEntity)

    @Query("SELECT * FROM sync_field_state WHERE accountId = :accountId AND articleId = :articleId")
    suspend fun states(accountId: String, articleId: String): List<SyncFieldStateEntity>

    @Query("SELECT * FROM sync_field_state WHERE accountId = :accountId AND field = :field AND articleId > :after ORDER BY articleId LIMIT :limit")
    suspend fun statesForFieldPage(
        accountId: String, field: String, after: String, limit: Int,
    ): List<SyncFieldStateEntity>

    @Query("SELECT * FROM sync_field_state WHERE accountId = :accountId")
    suspend fun allStates(accountId: String): List<SyncFieldStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putState(state: SyncFieldStateEntity)
}

@Database(entities = [ArticleEntity::class, ProcessingResultEntity::class, SyncOutboxEntity::class, SyncFieldStateEntity::class, SyncClockEntity::class, ReaderAnnotationEntity::class, CaptureQueueEntry::class, OfflineMediaJob::class, LateMediaOutboxEntry::class, FolioCollectionEntity::class, FolioTagEntity::class, ArticleCollectionEntity::class, ArticleTagEntity::class], version = 16, exportSchema = false)
abstract class ArticleDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
    abstract fun syncDao(): SyncDao
    abstract fun annotationDao(): ReaderAnnotationDao
    abstract fun organizationDao(): OrganizationDao
    abstract fun captureQueueDao(): CaptureQueueDao
    abstract fun offlineMediaDao(): OfflineMediaDao
    abstract fun lateMediaOutboxDao(): LateMediaOutboxDao

    /** Rebuilds the derived local FTS projection without touching source records. */
    internal fun rebuildLibrarySearchIndex() = runInTransaction {
        val db = openHelper.writableDatabase
        listOf(
            "library_search_articles_ai", "library_search_articles_au", "library_search_articles_ad",
            "library_search_annotations_ai", "library_search_annotations_au", "library_search_annotations_ad",
        ).forEach { db.execSQL("DROP TRIGGER IF EXISTS $it") }
        db.execSQL("DROP TABLE IF EXISTS library_search_fts")
        db.execSQL("DROP TABLE IF EXISTS library_search_meta")
        Companion.createLibrarySearchIndex(db)
    }

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE articles ADD COLUMN archivedAt INTEGER")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE articles ADD COLUMN isRead INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_2 = object : Migration(3, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE articles_v2 (
                    id TEXT NOT NULL PRIMARY KEY,
                    url TEXT,
                    title TEXT NOT NULL,
                    author TEXT,
                    excerpt TEXT,
                    sourceKind TEXT NOT NULL,
                    snapshotFile TEXT,
                    primaryMarkdown TEXT NOT NULL,
                    primaryProcessor TEXT,
                    createdAt INTEGER NOT NULL,
                    error TEXT,
                    archivedAt INTEGER
                )""".trimIndent())
                db.execSQL("""INSERT INTO articles_v2 (
                    id, url, title, author, excerpt, sourceKind, snapshotFile,
                    primaryMarkdown, primaryProcessor, createdAt, error, archivedAt
                ) SELECT id, url, title, author, excerpt, sourceKind, snapshotFile,
                    primaryMarkdown, primaryProcessor, createdAt, error, archivedAt
                    FROM articles""".trimIndent())
                db.execSQL("DROP TABLE articles")
                db.execSQL("ALTER TABLE articles_v2 RENAME TO articles")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE articles ADD COLUMN readProgress REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE articles ADD COLUMN lastOpenedAt INTEGER")
                db.execSQL("CREATE TABLE IF NOT EXISTS sync_outbox (operationId TEXT NOT NULL PRIMARY KEY, accountId TEXT NOT NULL, articleId TEXT NOT NULL, revision INTEGER NOT NULL, fieldsJson TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_outbox_accountId_revision ON sync_outbox(accountId, revision)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_outbox_accountId_articleId ON sync_outbox(accountId, articleId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS sync_field_state (accountId TEXT NOT NULL, articleId TEXT NOT NULL, field TEXT NOT NULL, revision INTEGER NOT NULL, operationId TEXT NOT NULL, valueJson TEXT NOT NULL, PRIMARY KEY(accountId, articleId, field))")
                db.execSQL("CREATE TABLE IF NOT EXISTS sync_clock (accountId TEXT NOT NULL PRIMARY KEY, revision INTEGER NOT NULL)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS reader_annotations (articleId TEXT NOT NULL, id TEXT NOT NULL, quote TEXT NOT NULL, note TEXT NOT NULL, block INTEGER, createdAt INTEGER NOT NULL, deleted INTEGER NOT NULL, PRIMARY KEY(articleId, id), FOREIGN KEY(articleId) REFERENCES articles(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reader_annotations_articleId ON reader_annotations(articleId)")
            }
        }

        internal val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS capture_queue (id TEXT NOT NULL PRIMARY KEY, payload TEXT, status TEXT NOT NULL, createdAt INTEGER NOT NULL, attempts INTEGER NOT NULL, lease TEXT, articleId TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_capture_queue_status_createdAt ON capture_queue(status, createdAt)")
            }
        }

        // Two released/installed development histories used schema version 6.
        // test/folio-roadmap (1325a5c4) used rawText/state/token, while main uses
        // payload/status/lease. Room validates the final schema after migration.
        // Only rebuild the exact known historical layout; unknown layouts fail
        // closed rather than losing queued content or the article library.
        private fun reconcileCaptureQueueV6(db: SupportSQLiteDatabase) {
            val columns = db.query("PRAGMA table_info(capture_queue)").use { cursor ->
                val name = cursor.getColumnIndexOrThrow("name")
                buildSet { while (cursor.moveToNext()) add(cursor.getString(name)) }
            }
            val canonical = setOf("id", "payload", "status", "createdAt", "attempts", "lease", "articleId")
            if (columns == canonical) return
            val legacy = setOf("id", "rawText", "title", "requiresNetwork", "state",
                "createdAt", "updatedAt", "attempts", "token", "articleId", "error")
            check(columns == legacy) { "Unsupported capture_queue v6 layout; migration aborted without data loss." }

            fun count(sql: String): Long = db.query(sql).use { cursor ->
                check(cursor.moveToFirst())
                cursor.getLong(0)
            }
            val originalCount = count("SELECT COUNT(*) FROM capture_queue")
            // Copy before renaming/dropping the source. Abort the entire Room
            // migration if a single row is lost or an active payload disappears.
            db.execSQL("CREATE TABLE capture_queue_v7 (id TEXT NOT NULL PRIMARY KEY, payload TEXT, status TEXT NOT NULL, createdAt INTEGER NOT NULL, attempts INTEGER NOT NULL, lease TEXT, articleId TEXT)")
            // Keep the original payload, ID, time, attempt count and article
            // reference. Active operations lost their old lease on upgrade:
            // restart them from pending, never pretend they were saved.
            // Terminal states remain terminal; unknown states require review.
            db.execSQL("""
                INSERT INTO capture_queue_v7 (id, payload, status, createdAt, attempts, lease, articleId)
                SELECT id,
                    CASE WHEN state IN ('saved','cancelled') THEN NULL ELSE rawText END,
                    CASE
                        WHEN state IN ('saved','cancelled','failed') THEN state
                        WHEN state IN ('queued','processing','downloading','extracting','saving')
                            AND rawText IS NOT NULL THEN 'pending'
                        ELSE 'failed'
                    END,
                    createdAt, attempts, NULL, articleId
                FROM capture_queue
            """.trimIndent())
            check(count("SELECT COUNT(*) FROM capture_queue_v7") == originalCount) {
                "Capture migration row count mismatch"
            }
            check(count("SELECT COUNT(*) FROM capture_queue AS old LEFT JOIN capture_queue_v7 AS new ON old.id = new.id WHERE new.id IS NULL OR (old.state NOT IN ('saved','cancelled') AND old.rawText IS NOT new.payload)") == 0L) {
                "Capture migration payload mismatch"
            }
            db.execSQL("DROP TABLE capture_queue")
            db.execSQL("ALTER TABLE capture_queue_v7 RENAME TO capture_queue")
            db.execSQL("CREATE INDEX index_capture_queue_status_createdAt ON capture_queue(status, createdAt)")
        }

        internal val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                reconcileCaptureQueueV6(db)
                db.execSQL("CREATE TABLE IF NOT EXISTS offline_media_jobs (articleId TEXT NOT NULL PRIMARY KEY, status TEXT NOT NULL, eligible INTEGER NOT NULL, present INTEGER NOT NULL, FOREIGN KEY(articleId) REFERENCES articles(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
            }
        }

        internal val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS late_media_outbox (id TEXT NOT NULL PRIMARY KEY, accountId TEXT NOT NULL, articleId TEXT NOT NULL, bodyRevision INTEGER NOT NULL, bodyOperationId TEXT NOT NULL, reference TEXT NOT NULL, mime TEXT NOT NULL, imageHash TEXT NOT NULL, FOREIGN KEY(articleId) REFERENCES articles(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_late_media_outbox_articleId ON late_media_outbox(articleId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_late_media_outbox_accountId_id ON late_media_outbox(accountId, id)")
            }
        }

        internal val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE capture_queue ADD COLUMN selectedText INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE capture_queue ADD COLUMN failureCode TEXT")
            }
        }

        internal val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_articles_sourceKind_url_createdAt ON articles(sourceKind, url, createdAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_articles_snapshotFile ON articles(snapshotFile)")
            }
        }

        internal val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE articles ADD COLUMN contentRevision INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE processing_results ADD COLUMN mutationRevision INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE articles ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS folio_collections (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, normalizedName TEXT NOT NULL, createdAt INTEGER NOT NULL, deleted INTEGER NOT NULL DEFAULT 0)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_field_state_accountId_field_articleId ON sync_field_state(accountId, field, articleId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_folio_collections_normalizedName ON folio_collections(normalizedName)")
                db.execSQL("CREATE TABLE IF NOT EXISTS folio_tags (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, normalizedName TEXT NOT NULL, createdAt INTEGER NOT NULL, deleted INTEGER NOT NULL DEFAULT 0)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_folio_tags_normalizedName ON folio_tags(normalizedName)")
                db.execSQL("CREATE TABLE IF NOT EXISTS article_collections (articleId TEXT NOT NULL, collectionId TEXT NOT NULL, deleted INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(articleId, collectionId), FOREIGN KEY(articleId) REFERENCES articles(id) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(collectionId) REFERENCES folio_collections(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_article_collections_collectionId_articleId ON article_collections(collectionId, articleId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS article_tags (articleId TEXT NOT NULL, tagId TEXT NOT NULL, deleted INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(articleId, tagId), FOREIGN KEY(articleId) REFERENCES articles(id) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(tagId) REFERENCES folio_tags(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_article_tags_tagId_articleId ON article_tags(tagId, articleId)")
            }
        }

        internal val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) = createLibrarySearchIndex(db)
        }

        internal val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reader_annotations ADD COLUMN highlightColor TEXT NOT NULL DEFAULT 'amber'")
            }
        }

        internal val LIBRARY_SEARCH_CALLBACK = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                createLibrarySearchIndex(db)
            }
        }

        /** Search data is a rebuildable local projection; source tables remain authoritative. */
        internal fun createLibrarySearchIndex(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS library_search_meta (rowid INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, kind TEXT NOT NULL, articleId TEXT NOT NULL, annotationId TEXT, createdAt INTEGER NOT NULL)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_library_search_meta_articleId ON library_search_meta(articleId)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_library_search_meta_article ON library_search_meta(articleId) WHERE kind = 'article'")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_library_search_meta_annotation ON library_search_meta(articleId, annotationId) WHERE annotationId IS NOT NULL")
            db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS library_search_fts USING fts4(title, body, tokenize=unicode61 'remove_diacritics=2')")

            db.execSQL("""
                INSERT INTO library_search_meta(kind, articleId, annotationId, createdAt)
                SELECT 'article', id, NULL, createdAt FROM articles
                WHERE NOT EXISTS (
                    SELECT 1 FROM library_search_meta m
                    WHERE m.kind = 'article' AND m.articleId = articles.id
                )
            """.trimIndent())
            db.execSQL("""
                INSERT INTO library_search_fts(rowid, title, body)
                SELECT m.rowid, a.title,
                    TRIM(COALESCE(a.author, '') || ' ' || COALESCE(a.excerpt, '') || ' ' || a.primaryMarkdown)
                FROM library_search_meta m
                JOIN articles a ON a.id = m.articleId
                WHERE m.kind = 'article'
                  AND NOT EXISTS (SELECT 1 FROM library_search_fts f WHERE f.rowid = m.rowid)
            """.trimIndent())
            db.execSQL("""
                INSERT INTO library_search_meta(kind, articleId, annotationId, createdAt)
                SELECT CASE WHEN LENGTH(TRIM(note)) > 0 THEN 'note' ELSE 'highlight' END,
                    articleId, id, createdAt
                FROM reader_annotations a
                WHERE deleted = 0
                  AND (LENGTH(TRIM(quote)) > 0 OR LENGTH(TRIM(note)) > 0)
                  AND NOT EXISTS (
                    SELECT 1 FROM library_search_meta m
                    WHERE m.articleId = a.articleId AND m.annotationId = a.id
                )
            """.trimIndent())
            db.execSQL("""
                INSERT INTO library_search_fts(rowid, title, body)
                SELECT m.rowid, '', TRIM(COALESCE(r.quote, '') || ' ' || COALESCE(r.note, ''))
                FROM library_search_meta m
                JOIN reader_annotations r ON r.articleId = m.articleId AND r.id = m.annotationId
                JOIN articles a ON a.id = r.articleId
                WHERE m.annotationId IS NOT NULL
                  AND r.deleted = 0
                  AND NOT EXISTS (SELECT 1 FROM library_search_fts f WHERE f.rowid = m.rowid)
            """.trimIndent())

            db.execSQL("""
                CREATE TRIGGER IF NOT EXISTS library_search_articles_ai
                AFTER INSERT ON articles BEGIN
                    INSERT INTO library_search_meta(kind, articleId, annotationId, createdAt)
                    VALUES('article', NEW.id, NULL, NEW.createdAt);
                    INSERT INTO library_search_fts(rowid, title, body)
                    VALUES(last_insert_rowid(), NEW.title,
                        TRIM(COALESCE(NEW.author, '') || ' ' || COALESCE(NEW.excerpt, '') || ' ' || NEW.primaryMarkdown));
                END
            """.trimIndent())
            db.execSQL("""
                CREATE TRIGGER IF NOT EXISTS library_search_articles_au
                AFTER UPDATE OF title, author, excerpt, primaryMarkdown ON articles
                WHEN OLD.title IS NOT NEW.title OR OLD.author IS NOT NEW.author
                  OR OLD.excerpt IS NOT NEW.excerpt OR OLD.primaryMarkdown IS NOT NEW.primaryMarkdown
                BEGIN
                    INSERT INTO library_search_meta(kind, articleId, annotationId, createdAt)
                    SELECT 'article', NEW.id, NULL, NEW.createdAt
                    WHERE NOT EXISTS (
                        SELECT 1 FROM library_search_meta
                        WHERE kind = 'article' AND articleId = NEW.id
                    );
                    UPDATE library_search_fts
                    SET title = NEW.title,
                        body = TRIM(COALESCE(NEW.author, '') || ' ' || COALESCE(NEW.excerpt, '') || ' ' || NEW.primaryMarkdown)
                    WHERE rowid = (
                        SELECT rowid FROM library_search_meta
                        WHERE kind = 'article' AND articleId = NEW.id LIMIT 1
                    );
                    INSERT INTO library_search_fts(rowid, title, body)
                    SELECT m.rowid, NEW.title,
                        TRIM(COALESCE(NEW.author, '') || ' ' || COALESCE(NEW.excerpt, '') || ' ' || NEW.primaryMarkdown)
                    FROM library_search_meta m
                    WHERE m.kind = 'article' AND m.articleId = NEW.id
                      AND NOT EXISTS (SELECT 1 FROM library_search_fts f WHERE f.rowid = m.rowid);
                END
            """.trimIndent())
            db.execSQL("""
                CREATE TRIGGER IF NOT EXISTS library_search_articles_ad
                AFTER DELETE ON articles BEGIN
                    DELETE FROM library_search_fts
                    WHERE rowid IN (SELECT rowid FROM library_search_meta WHERE articleId = OLD.id);
                    DELETE FROM library_search_meta WHERE articleId = OLD.id;
                END
            """.trimIndent())
            db.execSQL("""
                CREATE TRIGGER IF NOT EXISTS library_search_annotations_ai
                AFTER INSERT ON reader_annotations
                WHEN NEW.deleted = 0 AND (LENGTH(TRIM(NEW.quote)) > 0 OR LENGTH(TRIM(NEW.note)) > 0)
                BEGIN
                    INSERT INTO library_search_meta(kind, articleId, annotationId, createdAt)
                    VALUES(
                        CASE WHEN LENGTH(TRIM(NEW.note)) > 0 THEN 'note' ELSE 'highlight' END,
                        NEW.articleId, NEW.id, NEW.createdAt
                    );
                    INSERT INTO library_search_fts(rowid, title, body)
                    SELECT m.rowid, '', TRIM(COALESCE(NEW.quote, '') || ' ' || COALESCE(NEW.note, ''))
                    FROM library_search_meta m JOIN articles a ON a.id = NEW.articleId
                    WHERE m.articleId = NEW.articleId AND m.annotationId = NEW.id;
                END
            """.trimIndent())
            db.execSQL("""
                CREATE TRIGGER IF NOT EXISTS library_search_annotations_au
                AFTER UPDATE ON reader_annotations BEGIN
                    DELETE FROM library_search_fts
                    WHERE rowid IN (
                        SELECT rowid FROM library_search_meta
                        WHERE articleId = OLD.articleId AND annotationId = OLD.id
                    );
                    DELETE FROM library_search_meta
                    WHERE articleId = OLD.articleId AND annotationId = OLD.id;
                    INSERT INTO library_search_meta(kind, articleId, annotationId, createdAt)
                    SELECT CASE WHEN LENGTH(TRIM(NEW.note)) > 0 THEN 'note' ELSE 'highlight' END,
                        NEW.articleId, NEW.id, NEW.createdAt
                    WHERE NEW.deleted = 0
                      AND (LENGTH(TRIM(NEW.quote)) > 0 OR LENGTH(TRIM(NEW.note)) > 0);
                    INSERT INTO library_search_fts(rowid, title, body)
                    SELECT m.rowid, '', TRIM(COALESCE(NEW.quote, '') || ' ' || COALESCE(NEW.note, ''))
                    FROM library_search_meta m JOIN articles a ON a.id = NEW.articleId
                    WHERE m.articleId = NEW.articleId AND m.annotationId = NEW.id;
                END
            """.trimIndent())
            db.execSQL("""
                CREATE TRIGGER IF NOT EXISTS library_search_annotations_ad
                AFTER DELETE ON reader_annotations BEGIN
                    DELETE FROM library_search_fts
                    WHERE rowid IN (
                        SELECT rowid FROM library_search_meta
                        WHERE articleId = OLD.articleId AND annotationId = OLD.id
                    );
                    DELETE FROM library_search_meta
                    WHERE articleId = OLD.articleId AND annotationId = OLD.id;
                END
            """.trimIndent())
        }

        @Volatile private var instance: ArticleDatabase? = null

        fun get(context: Context): ArticleDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                ArticleDatabase::class.java,
                "nous-articles.db",
            )
                .addMigrations(
                    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_2, MIGRATION_3_4, MIGRATION_4_5,
                    MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10,
                    MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15,
                    MIGRATION_15_16,
                )
                .addCallback(LIBRARY_SEARCH_CALLBACK)
                .build()
                .also { instance = it }
        }
    }
}
