package com.felipeserver.nous_readitlater.data

import org.json.JSONObject
import java.util.Locale

internal const val COLLECTION_RECORD_PREFIX = "nous_collection_"
internal const val TAG_RECORD_PREFIX = "nous_tag_"
internal const val COLLECTION_RECORD_FIELD = "collection"
internal const val TAG_RECORD_FIELD = "tag"
internal const val COLLECTION_MEMBERSHIP_PREFIX = "collection."
internal const val TAG_MEMBERSHIP_PREFIX = "tag."
private const val MAX_ORGANIZATION_NAME = 80
private val ORGANIZATION_ID = Regex("[A-Za-z0-9_-]{1,80}")

internal fun normalizeOrganizationName(raw: String): Pair<String, String> {
    val display = raw.trim().replace(Regex("\\s+"), " ")
    require(display.isNotBlank()) { "O nome não pode ficar vazio." }
    require(display.length <= MAX_ORGANIZATION_NAME) { "O nome deve ter até $MAX_ORGANIZATION_NAME caracteres." }
    return display to display.lowercase(Locale.ROOT)
}

internal fun collectionRecordId(id: String): String {
    require(ORGANIZATION_ID.matches(id))
    return COLLECTION_RECORD_PREFIX + id
}

internal fun tagRecordId(id: String): String {
    require(ORGANIZATION_ID.matches(id))
    return TAG_RECORD_PREFIX + id
}

internal fun collectionIdFromRecordId(recordId: String): String? =
    recordId.removePrefix(COLLECTION_RECORD_PREFIX).takeIf {
        recordId.startsWith(COLLECTION_RECORD_PREFIX) && ORGANIZATION_ID.matches(it)
    }

internal fun tagIdFromRecordId(recordId: String): String? =
    recordId.removePrefix(TAG_RECORD_PREFIX).takeIf {
        recordId.startsWith(TAG_RECORD_PREFIX) && ORGANIZATION_ID.matches(it)
    }

internal fun collectionIdFromMembershipField(field: String): String? =
    field.removePrefix(COLLECTION_MEMBERSHIP_PREFIX).takeIf {
        field.startsWith(COLLECTION_MEMBERSHIP_PREFIX) && ORGANIZATION_ID.matches(it)
    }

internal fun tagIdFromMembershipField(field: String): String? =
    field.removePrefix(TAG_MEMBERSHIP_PREFIX).takeIf {
        field.startsWith(TAG_MEMBERSHIP_PREFIX) && ORGANIZATION_ID.matches(it)
    }

internal fun FolioCollectionEntity.syncValue(): String = JSONObject()
    .put("name", name).put("createdAt", createdAt).toString()

internal fun FolioTagEntity.syncValue(): String = JSONObject()
    .put("name", name).put("createdAt", createdAt).toString()

internal fun decodeCollection(id: String, raw: String?): FolioCollectionEntity? = runCatching {
    requireNotNull(raw)
    require(raw.length <= 4096)
    val json = JSONObject(raw)
    val (name, normalized) = normalizeOrganizationName(json.getString("name"))
    val createdAt = json.getLong("createdAt")
    require(createdAt > 0L)
    FolioCollectionEntity(id, name, normalized, createdAt)
}.getOrNull()

internal fun decodeTag(id: String, raw: String?): FolioTagEntity? = runCatching {
    requireNotNull(raw)
    require(raw.length <= 4096)
    val json = JSONObject(raw)
    val (name, normalized) = normalizeOrganizationName(json.getString("name"))
    val createdAt = json.getLong("createdAt")
    require(createdAt > 0L)
    FolioTagEntity(id, name, normalized, createdAt)
}.getOrNull()
