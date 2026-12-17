package com.felipeserver.nous_readitlater.data

import androidx.sqlite.db.SimpleSQLiteQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.PriorityQueue
import kotlin.math.ln

internal enum class LibrarySearchKind(val storedValue: String) {
    ARTICLE("article"),
    NOTE("note"),
    HIGHLIGHT("highlight");

    companion object {
        fun fromStored(value: String): LibrarySearchKind? = entries.firstOrNull { it.storedValue == value }
    }
}

internal data class LibrarySearchResult(
    val kind: LibrarySearchKind,
    val articleId: String,
    val annotationId: String?,
    val articleTitle: String,
    val snippet: String,
    val archivedAt: Long?,
    val createdAt: Long,
    val score: Double,
)

/** Turns plain user input into an AND-only FTS expression; operators stay data, never syntax. */
internal object LibrarySearchQuery {
    private val tokenPattern = Regex("""[\p{L}\p{M}\p{N}]+""")

    fun compile(raw: String): String? {
        if (raw.length > 256) return null
        val tokens = tokenPattern.findAll(raw).map { it.value }.distinctBy { it.lowercase(Locale.ROOT) }.take(13).toList()
        if (tokens.isEmpty() || tokens.size > 12) return null
        // FTS4 treats adjacent quoted phrases as AND. Keep every token quoted so reserved
        // words remain literal data, while avoiding explicit-AND parser differences on Android SQLite.
        return tokens.joinToString(" ") { token ->
            "\"" + token.replace("\"", "\"\"") + "\""
        }
    }
}

internal class LibrarySearchRepository(private val database: ArticleDatabase) {
    suspend fun rebuild() = withContext(Dispatchers.IO) { database.rebuildLibrarySearchIndex() }

    suspend fun search(query: String, limit: Int = 50): List<LibrarySearchResult> = withContext(Dispatchers.IO) {
        val expression = LibrarySearchQuery.compile(query) ?: return@withContext emptyList()
        val resultLimit = limit.coerceIn(1, 100)
        val sql = """
            SELECT
                m.kind AS kind,
                m.articleId AS articleId,
                m.annotationId AS annotationId,
                a.title AS articleTitle,
                m.createdAt AS createdAt,
                a.archivedAt AS archivedAt,
                snippet(library_search_fts) AS snippet,
                matchinfo(library_search_fts, 'pcx') AS matchInfo
            FROM library_search_fts
            INNER JOIN library_search_meta m ON m.rowid = library_search_fts.rowid
            INNER JOIN articles a ON a.id = m.articleId
            WHERE library_search_fts MATCH ?
        """.trimIndent()
        val db = database.openHelper.readableDatabase
        val countCursor = db.query("SELECT COUNT(*) FROM library_search_fts")
        val totalDocuments = countCursor.use { if (it.moveToFirst()) it.getInt(0) else 0 }
        val cursor = db.query(SimpleSQLiteQuery(sql, arrayOf(expression)))
        val order = compareBy<LibrarySearchResult> { it.score }
            .thenBy { it.createdAt }
            .thenBy { it.articleId }
            .thenBy { it.annotationId.orEmpty() }
        val best = PriorityQueue(order)
        cursor.use { rows ->
            val kindIndex = rows.getColumnIndexOrThrow("kind")
            val articleIdIndex = rows.getColumnIndexOrThrow("articleId")
            val annotationIdIndex = rows.getColumnIndexOrThrow("annotationId")
            val titleIndex = rows.getColumnIndexOrThrow("articleTitle")
            val createdAtIndex = rows.getColumnIndexOrThrow("createdAt")
            val archivedAtIndex = rows.getColumnIndexOrThrow("archivedAt")
            val snippetIndex = rows.getColumnIndexOrThrow("snippet")
            val matchInfoIndex = rows.getColumnIndexOrThrow("matchInfo")
            while (rows.moveToNext()) {
                val kind = LibrarySearchKind.fromStored(rows.getString(kindIndex)) ?: continue
                val score = score(rows.getBlob(matchInfoIndex), totalDocuments)
                val result = LibrarySearchResult(
                    kind = kind,
                    articleId = rows.getString(articleIdIndex),
                    annotationId = if (rows.isNull(annotationIdIndex)) null else rows.getString(annotationIdIndex),
                    articleTitle = rows.getString(titleIndex),
                    snippet = rows.getString(snippetIndex).orEmpty(),
                    archivedAt = if (rows.isNull(archivedAtIndex)) null else rows.getLong(archivedAtIndex),
                    createdAt = rows.getLong(createdAtIndex),
                    score = score,
                )
                if (best.size < resultLimit) best.add(result)
                else if (order.compare(result, best.peek()) > 0) {
                    best.poll()
                    best.add(result)
                }
            }
        }
        best.toList().sortedWith(order.reversed())
    }

    private fun score(matchInfo: ByteArray, totalDocuments: Int): Double {
        if (matchInfo.size < 8 || matchInfo.size % Int.SIZE_BYTES != 0) return 0.0
        val data = ByteBuffer.wrap(matchInfo).order(ByteOrder.nativeOrder())
        val phrases = data.int
        val columns = data.int
        if (phrases !in 1..12 || columns !in 1..4 || data.remaining() != phrases * columns * 3 * Int.SIZE_BYTES) {
            return 0.0
        }
        var score = 0.0
        repeat(phrases) {
            repeat(columns) { column ->
                val hitsInRow = data.int
                val documentsWithHits = data.int
                data.int // Total hits in this column; retained by FTS4 for other ranking models.
                if (hitsInRow > 0 && documentsWithHits > 0) {
                    val corpus = totalDocuments.coerceAtLeast(documentsWithHits)
                    val inverseDocumentFrequency = ln(
                        1.0 + (corpus - documentsWithHits + 0.5) / (documentsWithHits + 0.5),
                    )
                    val columnWeight = if (column == 0) 5.0 else 1.0
                    val saturatedFrequency = hitsInRow.toDouble() / (hitsInRow + 1.2)
                    score += columnWeight * inverseDocumentFrequency * saturatedFrequency
                }
            }
        }
        return score
    }
}
