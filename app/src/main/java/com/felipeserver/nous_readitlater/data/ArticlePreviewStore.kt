package com.felipeserver.nous_readitlater.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CancellationException
import com.felipeserver.nous_readitlater.sync.OfflineImageFetcher
import com.felipeserver.nous_readitlater.sync.OfflineImagePolicy
import com.felipeserver.nous_readitlater.sync.SyncLocalImage

internal class ArticlePreviewStore(
    private val directory: File,
    private val fetchImage: suspend (String, Int) -> SyncLocalImage? = OfflineImageFetcher()::fetch,
) {
    fun fileFor(articleId: String): File? {
        if (!articleId.matches(Regex("[a-fA-F0-9-]+"))) return null
        return File(directory, "$articleId.jpg").takeIf { it.isFile && it.length() > 0L }
    }

    fun delete(articleId: String) {
        if (!articleId.matches(Regex("[a-fA-F0-9-]+"))) return
        File(directory, "$articleId.jpg").delete()
        File(directory, "$articleId.checked").delete()
    }

    suspend fun save(articleId: String, html: String, baseUrl: String): File? {
        if (fileFor(articleId) != null) return fileFor(articleId)
        if (!articleId.matches(Regex("[a-fA-F0-9-]+"))) return null
        directory.mkdirs()
        val checkedFile = File(directory, "$articleId.checked")
        if (checkedFile.exists() && System.currentTimeMillis() - checkedFile.lastModified() < RETRY_AFTER_MS) return null
        checkedFile.writeText(System.currentTimeMillis().toString())
        val imageUrl = findImageUrl(html, baseUrl) ?: return null
        val image = try {
            fetchImage(imageUrl, MAX_SOURCE_BYTES)
        } catch (cancelled: CancellationException) {
            // Cancellation is not a failed preview attempt; let the next foreground request retry.
            checkedFile.delete()
            throw cancelled
        } ?: return null
        if (image.originalRef != imageUrl || image.bytes.size !in 1..MAX_SOURCE_BYTES) return null
        val mime = OfflineImagePolicy.rasterMime(image.bytes) ?: return null
        if (mime != image.mimeType) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(image.bytes, 0, image.bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sample = calculateSampleSize(bounds.outWidth, bounds.outHeight)
        val bitmap = BitmapFactory.decodeByteArray(
            image.bytes, 0, image.bytes.size, BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return null
        val temporary = File(directory, "$articleId.jpg.tmp")
        var complete = false
        try {
            val compressed = temporary.outputStream().buffered().use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            }
            if (!compressed) return null
            complete = true
        } finally {
            bitmap.recycle()
            if (!complete) temporary.delete()
        }
        if (temporary.length() !in 1..MAX_PREVIEW_BYTES.toLong()) {
            temporary.delete()
            return null
        }
        val target = File(directory, "$articleId.jpg")
        if (!temporary.renameTo(target)) {
            temporary.delete()
            return fileFor(articleId)
        }
        return target
    }

    private fun findImageUrl(html: String, baseUrl: String): String? {
        val metaTags = META_TAG.findAll(html).map { it.value }.toList()
        val socialImage = metaTags.firstNotNullOfOrNull { tag ->
            val attrs = ATTRIBUTE.findAll(tag).associate { match ->
                match.groupValues[1].lowercase(Locale.ROOT) to match.groupValues[3]
            }
            val key = attrs["property"] ?: attrs["name"]
            if (key.equals("og:image", true) || key.equals("twitter:image", true)) attrs["content"] else null
        }
        val raw = socialImage ?: IMAGE_TAG.find(html)?.groupValues?.getOrNull(2) ?: return null
        // Keep the HTML attribute raw: resolveUrl owns the single entity-decoding step.
        return OfflineImagePolicy.resolveUrl(raw.trim(), baseUrl)
    }

    private fun calculateSampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (width / sample > MAX_DIMENSION || height / sample > MAX_DIMENSION) sample *= 2
        return sample
    }

    private companion object {
        val META_TAG = Regex("<meta\\b[^>]*>", RegexOption.IGNORE_CASE)
        val ATTRIBUTE = Regex("([\\w:-]+)\\s*=\\s*([\"'])(.*?)\\2", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val IMAGE_TAG = Regex("<img\\b[^>]*?\\bsrc\\s*=\\s*([\"'])(.*?)\\1", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        const val MAX_SOURCE_BYTES = 4 * 1024 * 1024
        const val MAX_PREVIEW_BYTES = 512 * 1024
        const val MAX_DIMENSION = 512
        const val JPEG_QUALITY = 82
        const val RETRY_AFTER_MS = 24 * 60 * 60 * 1000L
    }
}
