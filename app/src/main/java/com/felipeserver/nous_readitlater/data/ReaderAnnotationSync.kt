package com.felipeserver.nous_readitlater.data

import org.json.JSONObject

internal const val ANNOTATION_PREFIX = "annotation."

internal object ReaderHighlightColor {
    const val DEFAULT = "amber"
    private val supported = setOf(DEFAULT, "mint", "blue", "rose", "violet")
    private val safeId = Regex("[a-z][a-z0-9_-]{0,31}")

    fun isSupported(value: String): Boolean = value in supported

    /** Preserve syntactically safe future IDs so an older client does not erase newer palette choices. */
    fun normalize(value: String?): String =
        value?.takeIf { safeId.matches(it) } ?: DEFAULT
}

private const val MAX_QUOTE = 12000
private const val MAX_NOTE = 12000

internal fun ReaderAnnotationEntity.syncValue(): String? = if (deleted) null else JSONObject()
    .put("quote", quote).put("note", note).put("block", block ?: JSONObject.NULL)
    .put("createdAt", createdAt)
    .put("highlightColor", ReaderHighlightColor.normalize(highlightColor)).toString()

internal fun decodeAnnotation(articleId: String, field: String, value: String?): ReaderAnnotationEntity? {
    if (!field.startsWith(ANNOTATION_PREFIX)) return null
    val id = field.removePrefix(ANNOTATION_PREFIX)
    if (!id.matches(Regex("[A-Za-z0-9-]{1,80}"))) return null
    if (value == null) return ReaderAnnotationEntity(articleId, id, "", "", null, 0, true)
    if (value.length > 100_000) return null
    return runCatching {
        val json = JSONObject(value)
        val quote = json.getString("quote")
        val note = json.getString("note")
        require(quote.length <= MAX_QUOTE && note.length <= MAX_NOTE && (quote.isNotBlank() || note.isNotBlank()))
        val block = if (json.isNull("block")) null else json.getInt("block").takeIf { it > 0 }
        val color = ReaderHighlightColor.normalize(json.optString("highlightColor", ReaderHighlightColor.DEFAULT))
        ReaderAnnotationEntity(
            articleId, id, quote, note, block, json.getLong("createdAt"),
            highlightColor = color,
        )
    }.getOrNull()
}
