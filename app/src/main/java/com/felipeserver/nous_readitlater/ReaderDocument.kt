package com.felipeserver.nous_readitlater

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.felipeserver.nous_readitlater.sync.SyncMediaStore
import com.felipeserver.nous_readitlater.markdown.State
import com.felipeserver.nous_readitlater.markdown.parseMarkdown
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import kotlin.math.roundToInt

internal data class ReaderBlockRange(val start: Int, val end: Int)

/** Header at item 0, one item per top-level AST node, then the bottom reserve. */
internal data class ReaderDocumentIndex(
    val identity: String,
    val sourceLength: Int,
    val blocks: List<ReaderBlockRange>,
) {
    val itemCount: Int get() = blocks.size + 2

    fun fractionAt(item: Int, offset: Int, itemSize: Int): Float {
        if (item <= 0 || sourceLength <= 0) return 0f
        if (item > blocks.size) return 1f
        val block = blocks[item - 1]
        val within = if (itemSize > 0) (offset.toFloat() / itemSize).coerceIn(0f, 1f) else 0f
        return ((block.start + (block.end - block.start) * within) / sourceLength).coerceIn(0f, 1f)
    }

    fun itemAtFraction(fraction: Float): Int {
        val safe = fraction.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: 0f
        if (safe == 0f || blocks.isEmpty()) return 0
        if (safe == 1f) return itemCount - 1

        // Block end offsets are emitted in document order. Find the first end > offset
        // with lower-bound search so scroll-to-progress remains logarithmic for long articles.
        val offset = (safe * sourceLength).roundToInt()
        var low = 0
        var high = blocks.size
        while (low < high) {
            val middle = low + (high - low) / 2
            if (blocks[middle].end > offset) high = middle else low = middle + 1
        }
        return if (low == blocks.size) blocks.size else low + 1
    }
}

internal data class ReaderDocument(val state: State, val index: ReaderDocumentIndex?, val navigation: ReaderNavigationContent? = null)

private fun cleanedSource(markdown: String, title: String?, author: String?): String {
    val stripped = stripInlineSvg(markdown)
    return if (title == null) stripped else stripRedundantArticleLead(stripped, title, author)
}

private fun documentFrom(source: String, state: State): ReaderDocument {
    val index = (state as? State.Success)?.let {
        val digest = MessageDigest.getInstance("SHA-256").digest(source.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
        ReaderDocumentIndex(digest, source.length, it.node.children.map { node ->
            ReaderBlockRange(node.startOffset, node.endOffset)
        })
    }
    return ReaderDocument(state, index, (state as? State.Success)?.let(::readerNavigationContent))
}

internal suspend fun prepareReaderDocument(
    context: Context,
    articleId: String?,
    markdown: String,
    title: String? = null,
    author: String? = null,
): ReaderDocument {
    // Keep regex cleanup, filesystem probes and the native/JetBrains parser off the UI thread.
    val cleaned = withContext(Dispatchers.Default) { cleanedSource(markdown, title, author) }
    val expanded = withContext(Dispatchers.Default) {
        ReaderInternalLinks.promoteFragmentLinks(ReaderFootnotes.expand(cleaned))
    }
    val source = withContext(Dispatchers.IO) {
        articleId?.let { SyncMediaStore(context.applicationContext).resolveMarkdown(it, expanded) } ?: expanded
    }
    val parsed = ReaderMarkdownCache.getOrParse(source, context)
    return withContext(Dispatchers.Default) { documentFrom(source, parsed) }
}

@Composable
internal fun rememberReaderDocument(
    markdown: String,
    articleId: String?,
    title: String? = null,
    author: String? = null,
): ReaderDocument? {
    val context = LocalContext.current.applicationContext
    if (LocalInspectionMode.current) {
        // Compose MP is previewable without AndroidView. Show the real parser in previews.
        return remember(markdown, title, author) {
            val source = ReaderInternalLinks.promoteFragmentLinks(
                ReaderFootnotes.expand(cleanedSource(markdown, title, author)),
            )
            documentFrom(source, parseMarkdown(source))
        }
    }
    return key(context, articleId, markdown, title, author) {
        val document by produceState<ReaderDocument?>(initialValue = null) {
            value = try {
                prepareReaderDocument(context, articleId, markdown, title, author)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                ReaderDocument(State.Error(failure), null)
            }
        }
        document
    }
}
