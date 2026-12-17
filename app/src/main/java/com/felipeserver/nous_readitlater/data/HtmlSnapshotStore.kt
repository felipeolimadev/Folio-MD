package com.felipeserver.nous_readitlater.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Original capture is irreplaceable offline; GC never removes referenced files. */
internal class HtmlSnapshotStore(
    private val directory: File,
    loadCleanupCursor: () -> String? = { null },
    private val saveCleanupCursor: (String?) -> Unit = {},
) {
    // Maintenance is serialized by the repository capture mutex.
    private var cleanupCursor: String? = loadCleanupCursor()?.takeIf { it.length <= 255 }
    private val readableName = Regex("[a-fA-F0-9-]+\\.html\\.gz")
    private val orphanName = Regex("[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}\\.html\\.gz(?:\\.tmp)?")

    private fun regularFile(name: String): File? {
        val file = File(directory, name)
        return file.takeIf {
            it.isFile && it.canonicalFile == File(directory.canonicalFile, name)
        }
    }

    fun write(articleId: String, html: String): String {
        directory.mkdirs()
        val fileName = "$articleId.html.gz"
        require(readableName.matches(fileName))
        val target = File(directory, fileName)
        val temporary = File(directory, "$fileName.tmp")
        val bytes = html.toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_DECODED_BYTES) { "A captura HTML excede o limite local." }
        try {
            GZIPOutputStream(temporary.outputStream().buffered()).use { it.write(bytes) }
            if (!temporary.renameTo(target)) throw IllegalStateException("Não foi possível salvar a captura local.")
        } finally {
            temporary.delete()
        }
        return fileName
    }

    /** Missing/corrupt/oversize snapshots do not invalidate the saved Markdown. */
    fun read(fileName: String): String? {
        if (!readableName.matches(fileName)) return null
        return try {
            val file = regularFile(fileName) ?: return null
            if (file.length() > MAX_DECODED_BYTES + 65536L) return null
            val out = ByteArrayOutputStream()
            GZIPInputStream(file.inputStream().buffered()).use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n == -1) break
                    if (n > MAX_DECODED_BYTES - out.size()) return null
                    out.write(buffer, 0, n)
                }
            }
            Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(out.toByteArray())).toString()
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    fun delete(fileName: String) {
        if (readableName.matches(fileName)) regularFile(fileName)?.delete()
    }

    private fun oldOrphan(name: String, now: Long): File? {
        if (!orphanName.matches(name)) return null
        val file = regularFile(name) ?: return null
        val modified = file.lastModified()
        return file.takeIf { modified > 0 && modified <= now - GRACE_MILLIS }
    }

    fun deleteOrphan(name: String, now: Long = System.currentTimeMillis()): Boolean =
        oldOrphan(name, now)?.delete() == true

    suspend fun cleanupOrphans(
        now: Long = System.currentTimeMillis(),
        referencedNames: suspend (List<String>) -> Set<String>,
        deleteIfUnreferenced: suspend (String) -> Boolean,
    ): Int {
        val names = directory.list()?.sortedArray() ?: return 0
        val after = cleanupCursor
        val start = if (after == null) 0 else names.binarySearch(after).let {
            if (it >= 0) it + 1 else -it - 1
        }
        val end = minOf(names.size, start + MAX_VISITED)
        if (start >= end) {
            cleanupCursor = null
            saveCleanupCursor(null)
            return 0
        }
        // At most 512 bind parameters, even with temporary/final name pairs.
        val page = names.asList().subList(start, end)
        val candidates = page.filter(orphanName::matches)
            .flatMap { listOf(it, it.removeSuffix(".tmp")) }.distinct()
        val referenced = if (candidates.isEmpty()) emptySet() else referencedNames(candidates)
        var removed = 0
        var checked = 0
        var index = start
        while (index < end && checked < MAX_CANDIDATES) {
            currentCoroutineContext().ensureActive()
            val name = names[index++]
            if (name !in referenced && name.removeSuffix(".tmp") !in referenced && oldOrphan(name, now) != null) {
                checked++
                if (deleteIfUnreferenced(name)) removed++
            }
            cleanupCursor = name
        }
        // Continue on the next sweep even when earlier removals fail.
        if (index >= names.size) cleanupCursor = null
        // One checkpoint per successful sweep. Interrupted sweeps may repeat;
        // all removals are independently guarded and idempotent.
        saveCleanupCursor(cleanupCursor)
        return removed
    }

    companion object {
        // HTTP capture is bounded to 10 MiB; transcoding to UTF-8 may expand.
        internal const val MAX_DECODED_BYTES = 30 * 1024 * 1024
        internal const val GRACE_MILLIS = 24 * 60 * 60 * 1000L
        internal const val MAX_CANDIDATES = 32
        internal const val MAX_VISITED = 256
    }
}
