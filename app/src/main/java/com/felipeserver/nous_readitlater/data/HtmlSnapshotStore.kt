package com.felipeserver.nous_readitlater.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.file.DirectoryIteratorException
import java.nio.file.Files
import java.nio.charset.CodingErrorAction
import java.util.PriorityQueue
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
        if (!directory.isDirectory) return 0
        val pageResult = pageAfter(cleanupCursor) ?: return 0
        val names = pageResult.names
        if (names.isEmpty()) {
            if (cleanupCursor != null) {
                cleanupCursor = null
                saveCleanupCursor(null)
            }
            return 0
        }
        // At most 512 bind parameters, even with temporary/final name pairs.
        val candidates = names.filter(orphanName::matches)
            .flatMap { listOf(it, it.removeSuffix(".tmp")) }.distinct()
        val referenced = if (candidates.isEmpty()) emptySet() else referencedNames(candidates)
        var removed = 0
        var checked = 0
        var visited = 0
        while (visited < names.size && checked < MAX_CANDIDATES) {
            currentCoroutineContext().ensureActive()
            val name = names[visited++]
            if (name !in referenced && name.removeSuffix(".tmp") !in referenced && oldOrphan(name, now) != null) {
                checked++
                if (deleteIfUnreferenced(name)) removed++
            }
            cleanupCursor = name
        }
        if (visited >= names.size && !pageResult.hasMore) cleanupCursor = null
        // A bounded lexical checkpoint survives process death; DB reference and deletion checks stay transactional.
        saveCleanupCursor(cleanupCursor)
        return removed
    }

    private data class SnapshotNamePage(val names: List<String>, val hasMore: Boolean)

    /**
     * Keeps only the next lexical page in memory. DirectoryStream still scans
     * O(n) entries, but avoids materializing/sorting every File for each sweep.
     */
    private fun pageAfter(cursor: String?): SnapshotNamePage? = try {
        val selected = PriorityQueue<String>(MAX_VISITED + 1, compareByDescending<String> { it })
        var hasMore = false
        Files.newDirectoryStream(directory.toPath()).use { entries ->
            for (entry in entries) {
                val name = entry.fileName.toString()
                if (cursor == null || name > cursor) {
                    if (selected.size < MAX_VISITED) {
                        selected.add(name)
                    } else {
                        hasMore = true
                        if (name < selected.peek()) {
                            selected.poll()
                            selected.add(name)
                        }
                    }
                }
            }
        }
        SnapshotNamePage(selected.toList().sorted(), hasMore)
    } catch (_: IOException) {
        null
    } catch (_: DirectoryIteratorException) {
        null
    } catch (_: SecurityException) {
        null
    }

    companion object {
        // HTTP capture is bounded to 10 MiB; transcoding to UTF-8 may expand.
        internal const val MAX_DECODED_BYTES = 30 * 1024 * 1024
        internal const val GRACE_MILLIS = 24 * 60 * 60 * 1000L
        internal const val MAX_CANDIDATES = 32
        internal const val MAX_VISITED = 256
    }
}
