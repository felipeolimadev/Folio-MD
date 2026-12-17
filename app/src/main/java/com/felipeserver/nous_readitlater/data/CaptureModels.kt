package com.felipeserver.nous_readitlater.data

import java.net.URI

enum class SourceKind(val storedValue: String) {
    LINK("link"),
    TEXT("text"),
}

enum class ProcessorId(val storedValue: String, val displayName: String) {
    KLEAD("klead", "Klead"),
    READABILITY_XBERG("readability4k_xberg", "Readability4K + Xberg"),
}

data class SharedInput(
    val kind: SourceKind,
    val value: String,
    val url: String? = null,
)

object SharedInputParser {
    private val webUrl = Regex("https?://[^\\s<>\\\"']+", RegexOption.IGNORE_CASE)

    fun parse(raw: String?): SharedInput? {
        val text = raw?.trim()?.takeIf(String::isNotEmpty) ?: return null
        val candidate = webUrl.find(text)?.value?.trimEnd('.', ',', ';', ')', ']', '}', '!')
        val url = candidate?.let(::validatedHttpUrl)
        return if (url != null) {
            SharedInput(SourceKind.LINK, text, url)
        } else {
            SharedInput(SourceKind.TEXT, text)
        }
    }

    fun validatedHttpUrl(value: String): String? = runCatching {
        val uri = URI(value).normalize()
        val scheme = uri.scheme?.lowercase()
        if (scheme !in setOf("http", "https") || uri.host.isNullOrBlank() || uri.rawUserInfo != null) {
            return null
        }
        uri.toASCIIString()
    }.getOrNull()
}

/**
 * Compare only the HTTP origin's case and explicit default port.
 * The raw suffix is an opaque identity: no query sorting, tracking removal,
 * fragment removal, slash insertion, percent-decoding or case folding.
 */
internal data class CaptureUrlIdentity(val origin: String, val alternateOrigin: String, val suffix: String) {
    companion object {
        fun fromValidated(url: String): CaptureUrlIdentity {
            val uri = URI(url)
            val scheme = uri.scheme.lowercase(java.util.Locale.ROOT)
            val defaultPort = if (scheme == "https") 443 else 80
            val host = uri.host.lowercase(java.util.Locale.ROOT)
            val base = "$scheme://$host"
            val origin = if (uri.port == -1 || uri.port == defaultPort) base else "$base:${uri.port}"
            val alternate = if (uri.port == -1 || uri.port == defaultPort) "$base:$defaultPort" else origin
            val suffix = url.substring(uri.scheme.length + 3 + uri.rawAuthority.length)
            return CaptureUrlIdentity(origin, alternate, suffix)
        }
    }
}

data class ProcessingOutput(
    val markdown: String,
    val title: String? = null,
    val author: String? = null,
    val excerpt: String? = null,
    val warnings: List<String> = emptyList(),
)

data class SavedArticle(
    val id: String,
    val url: String?,
    val title: String,
    val author: String?,
    val excerpt: String?,
    val sourceKind: SourceKind,
    val snapshotFile: String?,
    val primaryMarkdown: String,
    val primaryProcessor: String?,
    val createdAt: Long,
    val error: String?,
    val archivedAt: Long? = null,
    val isRead: Boolean = false,
    val readProgress: Float = 0f,
    val lastOpenedAt: Long? = null,
    val isFavorite: Boolean = false,
)

internal fun selectContinueReadingArticle(articles: List<SavedArticle>): SavedArticle? = articles
    .asSequence()
    .filter { !it.isRead && it.archivedAt == null && it.readProgress < 1f }
    .maxWithOrNull(compareBy<SavedArticle> { it.lastOpenedAt }.thenBy { it.createdAt })

/** A durable, account-scoped article operation ready for transport. Values are JSON scalars or null. */
data class SyncChange(
    val articleId: String,
    val operationId: String,
    val revision: Long,
    val fields: Map<String, String?>,
)

data class SavedProcessingResult(
    val articleId: String,
    val processorId: String,
    val processorVersion: String,
    val markdown: String?,
    val title: String?,
    val author: String?,
    val excerpt: String?,
    val warnings: List<String>,
    val lastError: String?,
    val updatedAt: Long,
)

data class ArticleDetails(
    val article: SavedArticle,
    val results: List<SavedProcessingResult>,
)
