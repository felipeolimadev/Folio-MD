package com.felipeserver.nous_readitlater.sync

import org.json.JSONObject

/**
 * An immutable media-only descriptor, separate from the winning body operation.
 * This contract is intentionally not published until transport and replay are
 * validated together. Old V2 clients ignore this additional object prefix.
 */
internal data class DriveLateMedia(
    val articleId: String,
    val bodyRevision: Long,
    val bodyOperationId: String,
    val reference: String,
    val mime: String,
    val imageHash: String,
    val packId: String,
    val packHash: String,
) {
    init {
        require(DriveV2Codec.validId(articleId) && DriveV2Codec.validId(bodyOperationId))
        require(bodyRevision > 0 && DriveV2Codec.validId(packId))
        require(OfflineImagePolicy.supportedReferenceSyntax(reference))
        require(mime in setOf("image/png", "image/jpeg", "image/webp", "image/gif"))
        require(DIGEST.matches(imageHash) && DIGEST.matches(packHash))
    }

    fun encode(): ByteArray = DriveV2Codec.encode(JSONObject()
        .put("version", 2).put("kind", "late-media")
        .put("articleId", articleId).put("bodyRevision", bodyRevision)
        .put("bodyOperationId", bodyOperationId).put("reference", reference)
        .put("mime", mime).put("imageHash", imageHash)
        .put("packId", packId).put("packHash", packHash))

    fun verifyImage(pack: ByteArray): ByteArray {
        // Late-media packs are single-raster objects. Bound decompression to
        // the image budget, rather than the general V2 multi-image pack budget.
        require(pack.size <= OfflineImagePolicy.MAX_IMAGE_BYTES + 64 * 1024 &&
            DriveV2Codec.hash(pack) == packHash)
        val image = java.util.zip.ZipInputStream(pack.inputStream()).use { zip ->
            val entry = requireNotNull(zip.nextEntry)
            require(!entry.isDirectory && entry.name == imageHash)
            val data = DriveV2Codec.readBounded(zip, OfflineImagePolicy.MAX_IMAGE_BYTES)
            require(DriveV2Codec.hash(data) == imageHash)
            zip.closeEntry()
            require(zip.nextEntry == null)
            data
        }
        require(image.isNotEmpty())
        require(OfflineImagePolicy.rasterMime(image) == mime)
        return image
    }

    companion object {
        const val PREFIX = "folio-v2-media-"
        private val DIGEST = Regex("[0-9a-f]{64}")

        fun decode(name: String, bytes: ByteArray): DriveLateMedia {
            require(bytes.size <= 64 * 1024 && name == PREFIX + DriveV2Codec.hash(bytes))
            val doc = JSONObject(java.util.zip.GZIPInputStream(bytes.inputStream()).use {
                DriveV2Codec.readBounded(it, 64 * 1024)
            }.decodeToString())
            require(doc.getInt("version") == 2 && doc.getString("kind") == "late-media")
            return DriveLateMedia(doc.getString("articleId"), doc.getLong("bodyRevision"),
                doc.getString("bodyOperationId"), doc.getString("reference"), doc.getString("mime"),
                doc.getString("imageHash"), doc.getString("packId"), doc.getString("packHash"))
        }
    }
}
