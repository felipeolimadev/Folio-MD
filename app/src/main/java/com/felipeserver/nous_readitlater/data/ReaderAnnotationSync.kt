package com.felipeserver.nous_readitlater.data

import org.json.JSONObject

internal const val ANNOTATION_PREFIX = "annotation."
private const val MAX_QUOTE = 12000
private const val MAX_NOTE = 12000

internal fun ReaderAnnotationEntity.syncValue(): String? = if (deleted) null else JSONObject()
    .put("quote", quote).put("note", note).put("block", block ?: JSONObject.NULL)
    .put("createdAt", createdAt).toString()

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
        ReaderAnnotationEntity(articleId, id, quote, note, block, json.getLong("createdAt"))
    }.getOrNull()
}
