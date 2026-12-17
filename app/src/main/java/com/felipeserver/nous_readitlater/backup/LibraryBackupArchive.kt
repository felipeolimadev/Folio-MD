package com.felipeserver.nous_readitlater.backup

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Versioned, independently verifiable container for a local Folio library backup.
 *
 * This layer deliberately knows nothing about Room, Drive, accounts or encryption.
 * Callers provide repeatable streams for canonical records and persisted assets.
 */
internal object LibraryBackupArchive {
    const val FORMAT_ID = "com.nous.folio.library-backup"
    const val MANIFEST_NAME = "manifest.json"
    const val FORMAT_VERSION = 1

    const val MAX_ENTRIES = 10_000
    const val MAX_ENTRY_NAME_LENGTH = 240
    const val MAX_ENTRY_BYTES = 128L * 1024 * 1024
    const val MAX_TOTAL_BYTES = 2L * 1024 * 1024 * 1024
    const val MAX_MANIFEST_BYTES = 4L * 1024 * 1024
    const val MAX_ARCHIVE_BYTES = MAX_TOTAL_BYTES + 64L * 1024 * 1024

    private const val BUFFER_SIZE = 32 * 1024
    private val sha256Pattern = Regex("[0-9a-f]{64}")

    data class Metadata(
        val createdAt: Long,
        val appVersion: String,
        val databaseVersion: Int,
    )

    /** openStream must return a fresh stream on every call. */
    data class Source(
        val name: String,
        val size: Long,
        val openStream: () -> InputStream,
    )

    data class Entry(
        val name: String,
        val size: Long,
        val sha256: String,
    )

    data class Manifest(
        val createdAt: Long,
        val appVersion: String,
        val databaseVersion: Int,
        val entries: List<Entry>,
    )

    fun fileSource(name: String, file: File): Source {
        val path = file.toPath()
        require(Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            "Backup source must be a regular, non-symlink file"
        }
        val size = Files.size(path)
        return Source(name, size) {
            require(Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                "Backup source changed type or became a symlink"
            }
            Files.newInputStream(path)
        }
    }

    /**
     * Writes beside the destination, verifies the completed archive, then atomically publishes it.
     * Refuses an existing destination and publishes only a fully verified same-directory temp file.
     */
    fun create(destination: File, metadata: Metadata, sources: List<Source>): Manifest {
        validateMetadata(metadata)
        require(!destination.exists() && !Files.isSymbolicLink(destination.toPath())) {
            "Backup destination already exists"
        }
        val parent = destination.absoluteFile.parentFile
            ?: throw IllegalArgumentException("Backup destination needs a parent directory")
        require((parent.isDirectory || parent.mkdirs()) &&
            Files.isDirectory(parent.toPath(), LinkOption.NOFOLLOW_LINKS)) {
            "Backup destination directory is unavailable"
        }

        val ordered = validateSources(sources)
        val entries = ordered.map { source ->
            val actual = digestSource(source)
            require(actual.first == source.size) { "Backup source size changed during preflight" }
            Entry(source.name, actual.first, actual.second)
        }
        val manifest = Manifest(metadata.createdAt, metadata.appVersion, metadata.databaseVersion, entries)
        val manifestBytes = encodeManifest(manifest)
        require(manifestBytes.size.toLong() <= MAX_MANIFEST_BYTES) { "Backup manifest exceeds size limit" }

        val temporary = File.createTempFile(".folio-backup-", ".tmp", parent)
        try {
            FileOutputStream(temporary).use { fileOutput ->
                val zip = ZipOutputStream(BufferedOutputStream(fileOutput))
                try {
                    writeZipEntry(zip, MANIFEST_NAME, manifestBytes)
                    ordered.forEachIndexed { index, source ->
                        writeSource(zip, source, entries[index])
                    }
                    zip.finish()
                    zip.flush()
                    fileOutput.fd.sync()
                } finally {
                    zip.close()
                }
            }

            verify(temporary)
            Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE)
            return manifest
        } catch (failure: Throwable) {
            temporary.delete()
            throw failure
        }
    }

    /** Validates every ZIP member and its manifest digest without extracting any path. */
    fun verify(archive: File): Manifest {
        val path = archive.toPath()
        require(Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            "Backup archive must be a regular, non-symlink file"
        }
        require(archive.length() in 1..MAX_ARCHIVE_BYTES) { "Backup archive exceeds size limit or is empty" }

        ZipInputStream(BufferedInputStream(FileInputStream(archive))).use { zip ->
            val first = zip.nextEntry ?: throw IllegalArgumentException("Backup manifest is missing")
            require(first.name == MANIFEST_NAME && !first.isDirectory) {
                "Backup manifest must be the first ZIP entry"
            }
            val manifest = parseManifest(readBounded(zip, MAX_MANIFEST_BYTES))
            zip.closeEntry()

            val expected = manifest.entries.associateBy { it.name }
            val seen = hashSetOf<String>()
            while (true) {
                val member = zip.nextEntry ?: break
                validateEntryName(member.name)
                require(!member.isDirectory) { "Directory entries are not allowed in a backup" }
                require(seen.add(member.name)) { "Duplicate backup entry" }
                val record = expected[member.name]
                    ?: throw IllegalArgumentException("Archive contains an unlisted entry")
                val actual = digestStream(zip, record.size)
                require(actual.first == record.size && actual.second == record.sha256) {
                    "Backup entry failed size or SHA-256 verification"
                }
                zip.closeEntry()
            }
            require(seen.size == expected.size && seen.containsAll(expected.keys)) {
                "Backup is missing one or more manifest entries"
            }
            return manifest
        }
    }

    private fun validateMetadata(metadata: Metadata) {
        require(metadata.createdAt >= 0L)
        require(metadata.appVersion.isNotBlank() && metadata.appVersion.length <= 128 &&
            metadata.appVersion.none(Char::isISOControl))
        require(metadata.databaseVersion in 1..1_000)
    }

    private fun validateSources(sources: List<Source>): List<Source> {
        require(sources.size <= MAX_ENTRIES) { "Backup has too many entries" }
        val ordered = sources.sortedBy { it.name }
        val names = hashSetOf<String>()
        var total = 0L
        ordered.forEach { source ->
            validateEntryName(source.name)
            require(names.add(source.name)) { "Duplicate backup source name" }
            require(source.size in 0..MAX_ENTRY_BYTES) { "Backup entry exceeds size limit" }
            require(total <= MAX_TOTAL_BYTES - source.size) { "Backup exceeds total size limit" }
            total += source.size
        }
        return ordered
    }

    private fun validateEntryName(name: String) {
        require(name.isNotBlank() && name.length <= MAX_ENTRY_NAME_LENGTH) {
            "Invalid backup entry name length"
        }
        require(name != MANIFEST_NAME && !name.startsWith('/') && !name.endsWith('/') &&
            '\\' !in name && ':' !in name && name.none { it.isISOControl() }) {
            "Unsafe backup entry name"
        }
        val segments = name.split('/')
        require(segments.all { it.isNotEmpty() && it != "." && it != ".." }) {
            "Unsafe backup entry path"
        }
    }

    private fun digestSource(source: Source): Pair<Long, String> =
        source.openStream().use { digestStream(it, source.size) }

    private fun writeSource(zip: ZipOutputStream, source: Source, expected: Entry) {
        zip.putNextEntry(ZipEntry(source.name).apply { time = 0L })
        val actual = source.openStream().use { input -> copyAndDigest(input, zip, expected.size) }
        zip.closeEntry()
        require(actual.first == expected.size && actual.second == expected.sha256) {
            "Backup source changed between verification and archive write"
        }
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, bytes: ByteArray) {
        zip.putNextEntry(ZipEntry(name).apply { time = 0L })
        zip.write(bytes)
        zip.closeEntry()
    }

    private fun digestStream(input: InputStream, maxBytes: Long): Pair<Long, String> =
        copyAndDigest(input, null, maxBytes)

    private fun copyAndDigest(input: InputStream, output: ZipOutputStream?, maxBytes: Long): Pair<Long, String> {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_SIZE)
        var count = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            require(read == 0 || count <= maxBytes - read) { "Backup entry exceeds declared or allowed size" }
            if (read == 0) continue
            digest.update(buffer, 0, read)
            output?.write(buffer, 0, read)
            count += read
        }
        return count to digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    private fun readBounded(input: InputStream, maxBytes: Long): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            require(read == 0 || output.size().toLong() <= maxBytes - read) {
                "Backup manifest exceeds size limit"
            }
            if (read > 0) output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun encodeManifest(manifest: Manifest): ByteArray {
        val entries = JSONArray().apply {
            manifest.entries.forEach { entry ->
                put(JSONObject()
                    .put("name", entry.name)
                    .put("size", entry.size)
                    .put("sha256", entry.sha256))
            }
        }
        return JSONObject()
            .put("format", FORMAT_ID)
            .put("version", FORMAT_VERSION)
            .put("createdAt", manifest.createdAt)
            .put("appVersion", manifest.appVersion)
            .put("databaseVersion", manifest.databaseVersion)
            .put("entryCount", manifest.entries.size)
            .put("entries", entries)
            .toString()
            .toByteArray(Charsets.UTF_8)
    }

    private fun parseManifest(bytes: ByteArray): Manifest {
        val text = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
        val root = JSONObject(text)
        require(root.getString("format") == FORMAT_ID) { "Unsupported backup format" }
        require(root.getInt("version") == FORMAT_VERSION) { "Unsupported backup version" }

        val createdAt = root.getLong("createdAt")
        val appVersion = root.getString("appVersion")
        val databaseVersion = root.getInt("databaseVersion")
        validateMetadata(Metadata(createdAt, appVersion, databaseVersion))

        val array = root.getJSONArray("entries")
        val count = root.getInt("entryCount")
        require(count == array.length() && count <= MAX_ENTRIES) { "Invalid backup manifest entry count" }

        val entries = ArrayList<Entry>(count)
        val names = hashSetOf<String>()
        var total = 0L
        for (index in 0 until count) {
            val item = array.getJSONObject(index)
            val name = item.getString("name")
            validateEntryName(name)
            require(names.add(name)) { "Duplicate backup manifest entry" }
            val size = item.getLong("size")
            require(size in 0..MAX_ENTRY_BYTES) { "Backup manifest entry exceeds size limit" }
            require(total <= MAX_TOTAL_BYTES - size) { "Backup manifest exceeds total size limit" }
            total += size
            val hash = item.getString("sha256")
            require(sha256Pattern.matches(hash)) { "Invalid backup entry digest" }
            entries += Entry(name, size, hash)
        }
        return Manifest(createdAt, appVersion, databaseVersion, entries)
    }
}
