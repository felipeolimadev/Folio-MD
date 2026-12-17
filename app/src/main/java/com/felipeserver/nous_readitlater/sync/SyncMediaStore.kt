package com.felipeserver.nous_readitlater.sync

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.felipeserver.nous_readitlater.data.ArticlePreviewStore
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLDecoder
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/** A locally available image included in a sync snapshot. */
data class SyncLocalImage(
    val originalRef: String,
    val mimeType: String,
    val bytes: ByteArray,
)

/**
 * Stores only image bytes already present on this device. Remote references that have no local
 * original stay as-is, so restoring a snapshot never triggers a download.
 */
class SyncMediaStore(context: Context, storageDir: File = context.applicationContext.filesDir) {
    private val appContext = context.applicationContext
    private val root = File(storageDir, "sync-media")
    private val previews = ArticlePreviewStore(File(storageDir, "article-previews"))
    private val imageLoader: ImageLoader by lazy { SingletonImageLoader.get(appContext) }

    internal suspend fun readImageForExport(reference: String): SyncLocalImage? = withContext(Dispatchers.IO) {
        if (reference.isBlank() || reference.length > MAX_MEDIA_BYTES * 2) return@withContext null
        val uri = runCatching { Uri.parse(reference) }.getOrNull() ?: return@withContext null
        when (uri.scheme?.lowercase()) {
            "file" -> {
                val file = uri.path?.let(::File) ?: return@withContext null
                if (Files.isSymbolicLink(file.toPath()) ||
                    file.parentFile?.let { Files.isSymbolicLink(it.toPath()) } == true
                ) return@withContext null
            }
            "content", "data" -> Unit
            // Remote exports are disk-cache-only; no new network request is made here.
            "https" -> if (runCatching { OfflineImagePolicy.resolveUrl(reference) }.getOrNull() == null) {
                return@withContext null
            }
            else -> return@withContext null
        }
        val image = readLocalImage(reference, baseUrl = null) ?: return@withContext null
        val mimeType = OfflineImagePolicy.rasterMime(image.bytes) ?: return@withContext null
        SyncLocalImage(reference, mimeType, image.bytes)
    }

    suspend fun localImages(
        articleId: String, markdown: String, baseUrl: String? = null,
    ): List<SyncLocalImage> = withContext(Dispatchers.IO) {
        val found = LinkedHashMap<String, SyncLocalImage>()
        imageReferences(markdown).forEach { reference ->
            val restored = resolvedFile(articleId, reference)?.takeIf { it.length() in 1..MAX_MEDIA_BYTES.toLong() }?.let { file ->
                val mime = File(file.parentFile, file.name + ".mime").takeIf(File::isFile)?.readText() ?: "image/jpeg"
                SyncLocalImage(reference, mime, file.readBytes())
            }
            val image = restored ?: readLocalImage(reference, baseUrl) ?: return@forEach
            if (!isSupportedRaster(image.mimeType, image.bytes)) return@forEach
            found.putIfAbsent(image.originalRef, image)
        }
        previews.fileFor(articleId)?.let { file ->
            runCatching { if (file.length() in 1..MAX_MEDIA_BYTES.toLong()) file.readBytes() else null }
                .getOrNull()
                ?.takeIf { isSupportedRaster("image/jpeg", it) }
                ?.let { bytes -> found.putIfAbsent(COVER_REF, SyncLocalImage(COVER_REF, "image/jpeg", bytes)) }
        }
        found.values.toList()
    }

    suspend fun saveRestored(articleId: String, originalRef: String, mimeType: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
        if (!isSupportedRaster(mimeType, bytes)) return@withContext
        synchronized(writeGate) { writeImage(articleId, originalRef, mimeType, bytes) }
    }

    internal suspend fun saveCaptured(articleId: String, image: SyncLocalImage): Boolean = withContext(Dispatchers.IO) {
        if (!isSupportedRaster(image.mimeType, image.bytes)) return@withContext false
        synchronized(writeGate) {
            if (resolvedFile(articleId, image.originalRef) != null) false
            else if (root.walkTopDown().filter { it.isFile }.sumOf { it.length() } + image.bytes.size > MAX_CAPTURE_STORAGE) false
            else {
                writeImage(articleId, image.originalRef, image.mimeType, image.bytes)
                true
            }
        }
    }

    /** Read only an actual persisted eligible raster, never Coil/network or a local URL. */
    internal suspend fun readCapturedImage(
        articleId: String, reference: String, baseUrl: String? = null,
    ): SyncLocalImage? = withContext(Dispatchers.IO) {
        if (OfflineImagePolicy.resolveUrl(reference, baseUrl) == null) return@withContext null
        synchronized(writeGate) {
            val file = resolvedFile(articleId, reference) ?: return@synchronized null
            if (Files.isSymbolicLink(root.toPath()) || Files.isSymbolicLink(file.toPath()) || Files.isSymbolicLink(file.parentFile!!.toPath()) ||
                file.length() !in 1..OfflineImagePolicy.MAX_IMAGE_BYTES.toLong()) return@synchronized null
            val bytes = try {
                file.inputStream().use { DriveV2Codec.readBounded(it, OfflineImagePolicy.MAX_IMAGE_BYTES) }
            } catch (_: java.io.IOException) {
                return@synchronized null
            } catch (_: IllegalArgumentException) {
                return@synchronized null
            }
            val mime = OfflineImagePolicy.rasterMime(bytes) ?: return@synchronized null
            SyncLocalImage(reference, mime, bytes)
        }
    }

    /**
     * Caller holds a Room transaction containing the current article IDs.
     * Never remove a live article's media, recent writes, unknown layouts,
     * symlinks, or anything outside the dedicated hashed sync-media directory.
     * Late Drive writes may create new orphans; future passes revisit them.
     */
    internal suspend fun cleanupOrphans(
        liveArticleIds: List<String>,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int = withContext(Dispatchers.IO) {
        val live = liveArticleIds.mapTo(hashSetOf(), ::sha256)
        val cutoff = nowMillis - ORPHAN_GRACE_MILLIS
        synchronized(writeGate) {
            if (Files.isSymbolicLink(root.toPath()) || !root.isDirectory) return@synchronized 0
            var removed = 0
            val directories = root.listFiles().orEmpty().asSequence()
                .filter { it.name !in live && HASH_NAME.matches(it.name) }
                .filter { !Files.isSymbolicLink(it.toPath()) && it.isDirectory }
                .filter { it.lastModified() in 1..cutoff }
                .sortedBy { it.lastModified() }
            var attempted = 0
            for (directory in directories) {
                if (attempted >= MAX_ORPHAN_DIRECTORIES) break
                val children = directory.listFiles() ?: continue
                if (children.any { child ->
                        Files.isSymbolicLink(child.toPath()) || !child.isFile ||
                            !MEDIA_FILE_NAME.matches(child.name) || child.lastModified() !in 1..cutoff
                    }) continue
                attempted++
                // No recursion. Only store-generated filenames may be removed.
                if (children.all { it.delete() } && directory.delete()) removed++
            }
            removed
        }
    }

    private fun writeImage(articleId: String, originalRef: String, mimeType: String, bytes: ByteArray) {
        require(articleId.isNotBlank() && originalRef.isNotBlank())
        require(isSupportedRaster(mimeType, bytes))
        val directory = articleDirectory(articleId)
        directory.mkdirs()
        val target = File(directory, referenceKey(originalRef))
        val temporary = File.createTempFile(target.name + "-", ".tmp", directory)
        try {
            temporary.outputStream().buffered().use { it.write(bytes) }
            try {
                Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            File(directory, target.name + ".mime").writeText(mimeType)
        } finally {
            temporary.delete()
        }
    }

    /** Rewrites only references with a persisted local copy; lazy srcset groups are all-or-nothing. */
    fun resolveMarkdown(articleId: String, markdown: String): String {
        val refs = MarkdownMediaReferences.inline(markdown)
        if (refs.isEmpty()) return markdown
        data class Replacement(val start: Int, val end: Int, val value: String)
        val replacements = mutableListOf<Replacement>()

        refs.filter { it.srcsetReplacement == null }.forEach { ref ->
            val local = resolvedFile(articleId, ref.reference) ?: return@forEach
            val uri = Uri.fromFile(local).toString()
            val value = when {
                ref.altText != null -> "![${ref.altText}]($uri${ref.titleSuffix.orEmpty()})"
                ref.replacementPrefix.isNotEmpty() -> ref.replacementPrefix + uri
                else -> uri
            }
            replacements += Replacement(ref.start, ref.end, value)
        }

        val groups = refs.mapNotNull { ref ->
            ref.srcsetReplacement?.let { it to ref }
        }.groupBy({ it.first }, { it.second })
        for ((group, candidates) in groups) {
            val ordered = candidates.sortedBy { it.start }
            val localFiles = ordered.map { resolvedFile(articleId, it.reference) }
            if (localFiles.any { it == null }) continue

            val value = StringBuilder(group.sourceValue.length)
            var cursor = 0
            var valid = true
            for (index in ordered.indices) {
                val ref = ordered[index]
                val start = ref.start - group.sourceValueStart
                val end = ref.end - group.sourceValueStart
                if (start < cursor || end < start || end > group.sourceValue.length) {
                    valid = false
                    break
                }
                value.append(group.sourceValue, cursor, start)
                value.append(Uri.fromFile(localFiles[index]!!).toString())
                cursor = end
            }
            if (!valid) continue
            value.append(group.sourceValue, cursor, group.sourceValue.length)
            replacements += Replacement(
                group.targetStart, group.targetEnd, group.targetPrefix + value.toString(),
            )
        }

        if (replacements.isEmpty()) return markdown
        return buildString(markdown.length) {
            var offset = 0
            for (replacement in replacements.sortedBy { it.start }) {
                if (replacement.start < offset || replacement.end < replacement.start ||
                    replacement.end > markdown.length
                ) continue
                append(markdown, offset, replacement.start)
                append(replacement.value)
                offset = replacement.end
            }
            append(markdown, offset, markdown.length)
        }
    }

    fun resolveReference(articleId: String, originalRef: String): String? =
        resolveFile(articleId, originalRef)?.let(Uri::fromFile)?.toString()

    fun resolveFile(articleId: String, originalRef: String): File? =
        resolvedFile(articleId, originalRef)

    private suspend fun readLocalImage(reference: String, baseUrl: String?): SyncLocalImage? {
        if (reference == COVER_REF) return null
        if (reference.startsWith("http://", true) || reference.startsWith("https://", true)) {
            return readCachedRemoteImage(reference)
        }
        // Relative web assets are included only from the bounded, persisted offline capture.
        // Do not export an arbitrary Coil cache entry for a protocol-relative/private host.
        if (reference.startsWith("data:image/", ignoreCase = true)) {
            val comma = reference.indexOf(',')
            if (comma < 0) return null
            val metadata = reference.substring(5, comma)
            val mime = metadata.substringBefore(';').ifBlank { "image/*" }
            if (!mime.startsWith("image/", true)) return null
            val payload = reference.substring(comma + 1)
            val decoded = runCatching {
                if (metadata.contains(";base64", true)) Base64.decode(payload, Base64.DEFAULT)
                else URLDecoder.decode(payload, Charsets.UTF_8.name()).toByteArray(Charsets.UTF_8)
            }.getOrNull()?.takeIf(ByteArray::isNotEmpty) ?: return null
            if (decoded.size > MAX_MEDIA_BYTES) return null
            return SyncLocalImage(reference, mime, decoded)
        }
        val uri = runCatching { Uri.parse(reference) }.getOrNull() ?: return null
        // With a web base URL, an unresolved relative destination is not a process-relative file.
        if (baseUrl != null && uri.scheme.isNullOrEmpty()) return null
        val file = when (uri.scheme?.lowercase()) {
            "file" -> uri.path?.let(::File)
            null, "" -> File(reference)
            "content" -> runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val bytes = input.readBytes()
                    if (bytes.isEmpty() || bytes.size > MAX_MEDIA_BYTES) null else bytes
                }?.let { bytes ->
                    val mime = appContext.contentResolver.getType(uri) ?: "image/*"
                    if (mime.startsWith("image/", true)) return SyncLocalImage(reference, mime, bytes)
                    null
                }
            }.getOrNull()?.let { return it }
            else -> null
        } ?: return null
        if (!file.isFile || file.length() !in 1..MAX_MEDIA_BYTES.toLong()) return null
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return null
        if (bytes.isEmpty() || bytes.size > MAX_MEDIA_BYTES) return null
        val mime = appContext.contentResolver.getType(Uri.fromFile(file))
            ?: when (file.extension.lowercase()) {
                "png" -> "image/png"
                "gif" -> "image/gif"
                "webp" -> "image/webp"
                "svg" -> "image/svg+xml"
                else -> "image/jpeg"
            }
        return SyncLocalImage(reference, mime, bytes)
    }

    /** Reads Coil's existing disk entry only; network and memory cache reads are disabled. */
    private suspend fun readCachedRemoteImage(reference: String): SyncLocalImage? {
        val request = ImageRequest.Builder(appContext)
            .data(reference)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.READ_ONLY)
            .networkCachePolicy(CachePolicy.DISABLED)
            .build()
        val result = runCatching { imageLoader.execute(request) }.getOrNull() as? SuccessResult ?: return null
        val key = result.diskCacheKey ?: return null
        val cacheFile = runCatching {
            imageLoader.diskCache?.openSnapshot(key)?.use { snapshot -> File(snapshot.data.toString()) }
        }.getOrNull() ?: return null
        if (!cacheFile.isFile || cacheFile.length() !in 1..MAX_MEDIA_BYTES.toLong()) return null
        val bytes = runCatching { cacheFile.readBytes() }.getOrNull()?.takeIf(ByteArray::isNotEmpty) ?: return null
        if (bytes.size > MAX_MEDIA_BYTES) return null
        val mime = appContext.contentResolver.getType(Uri.parse(reference))
            ?: when (Uri.parse(reference).lastPathSegment?.substringAfterLast('.', "")?.lowercase()) {
                "png" -> "image/png"
                "gif" -> "image/gif"
                "webp" -> "image/webp"
                "svg" -> "image/svg+xml"
                else -> "image/jpeg"
            }
        return SyncLocalImage(reference, mime, bytes)
    }

    private fun isSupportedRaster(mimeType: String, bytes: ByteArray): Boolean {
        if (bytes.size !in 1..MAX_MEDIA_BYTES) return false
        val detected = OfflineImagePolicy.rasterMime(bytes) ?: return false
        return detected.equals(mimeType.substringBefore(';').trim(), ignoreCase = true)
    }

    private fun resolvedFile(articleId: String, reference: String): File? {
        if (reference == COVER_REF) previews.fileFor(articleId)?.let { return it }
        val file = File(articleDirectory(articleId), referenceKey(reference))
        return file.takeIf { it.isFile && it.length() > 0L }
    }

    private fun articleDirectory(articleId: String): File = File(root, sha256(articleId))

    private fun referenceKey(reference: String): String = sha256(reference)

    private fun imageReferences(markdown: String): Sequence<String> =
        MarkdownMediaReferences.inline(markdown).asSequence().map { it.reference }.distinct()

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

    companion object {
        private val writeGate = Any()
        internal const val ORPHAN_GRACE_MILLIS = 24L * 60 * 60 * 1000
        private const val MAX_ORPHAN_DIRECTORIES = 32
        private val HASH_NAME = Regex("[0-9a-f]{64}")
        private val MEDIA_FILE_NAME = Regex("[0-9a-f]{64}(\\.mime|-[0-9]+\\.tmp)?")
        private const val MAX_CAPTURE_STORAGE = 256L * 1024 * 1024
        const val COVER_REF = "nous:cover"
        private const val MAX_MEDIA_BYTES = 20 * 1024 * 1024
    }
}
