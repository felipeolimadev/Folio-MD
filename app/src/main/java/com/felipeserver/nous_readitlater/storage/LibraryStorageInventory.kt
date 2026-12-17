package com.felipeserver.nous_readitlater.storage

import android.content.Context
import java.io.File
import java.io.IOException
import java.nio.file.FileVisitOption
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

internal enum class StorageCleanupPolicy {
    NEVER_AUTOMATIC,
    USER_CONFIRMATION,
    SAFE_CACHE,
}

internal enum class LibraryStorageCategory(
    val label: String,
    val cleanupPolicy: StorageCleanupPolicy,
) {
    DATABASE("Banco de dados", StorageCleanupPolicy.NEVER_AUTOMATIC),
    ARTICLE_SNAPSHOTS("Snapshots de artigos", StorageCleanupPolicy.NEVER_AUTOMATIC),
    OFFLINE_MEDIA("Mídia offline", StorageCleanupPolicy.NEVER_AUTOMATIC),
    ARTICLE_PREVIEWS("Prévias de artigos", StorageCleanupPolicy.USER_CONFIRMATION),
    SYNC_JOURNAL("Registros de sincronização", StorageCleanupPolicy.NEVER_AUTOMATIC),
    APP_CACHE("Cache do aplicativo", StorageCleanupPolicy.SAFE_CACHE),
    EXTERNAL_CACHE("Cache externo", StorageCleanupPolicy.SAFE_CACHE),
    PRIVATE_SETTINGS("Preferências privadas", StorageCleanupPolicy.NEVER_AUTOMATIC),
    NO_BACKUP("Dados excluídos de backup", StorageCleanupPolicy.NEVER_AUTOMATIC),
    OTHER_PRIVATE_FILES("Outros arquivos privados", StorageCleanupPolicy.NEVER_AUTOMATIC),
}

internal data class LibraryStorageRoot(
    val category: LibraryStorageCategory,
    val directory: File,
    val excludedChildNames: Set<String> = emptySet(),
)

/** Logical file sizes only; symlink targets and file contents are never read. */
internal data class LibraryStorageUsage(
    val category: LibraryStorageCategory,
    val rootExists: Boolean,
    val bytes: Long,
    val fileCount: Long,
    val symlinkCount: Long,
    val unreadableCount: Long,
    val truncated: Boolean,
) {
    val requiresReview: Boolean
        get() = truncated || symlinkCount > 0L || unreadableCount > 0L
}

/**
 * A snapshot with truncation, unreadable entries or symlinks is only a lower-bound estimate.
 * It must never be treated as proof that persistent content is safe to remove.
 */
internal data class LibraryStorageInventorySnapshot(
    val categories: List<LibraryStorageUsage>,
) {
    val totalSymlinkCount: Long
        get() = categories.fold(0L) { total, usage -> saturatedAdd(total, usage.symlinkCount) }

    val totalUnreadableCount: Long
        get() = categories.fold(0L) { total, usage -> saturatedAdd(total, usage.unreadableCount) }

    val truncatedCategories: List<LibraryStorageCategory>
        get() = categories.filter { it.truncated }.map { it.category }

    val totalBytes: Long
        get() = categories.fold(0L) { total, usage -> saturatedAdd(total, usage.bytes) }

    val totalFiles: Long
        get() = categories.fold(0L) { total, usage -> saturatedAdd(total, usage.fileCount) }

    val isComplete: Boolean
        get() = categories.none { it.requiresReview }
}

internal object LibraryStorageInventory {
    const val DEFAULT_MAX_ENTRIES_PER_ROOT = 20_000

    private val knownPrivateDirectories = setOf(
        "capture-snapshots",
        "sync-media",
        "article-previews",
        "drive-v2",
    )

    fun roots(context: Context): List<LibraryStorageRoot> {
        val app = context.applicationContext ?: context
        val files = app.filesDir
        val databasePath = app.getDatabasePath("nous-articles.db")
        val databaseRoot = databasePath.parentFile ?: databasePath
        val sharedPreferences = File(app.applicationInfo.dataDir, "shared_prefs")
        val roots = mutableListOf(
            LibraryStorageRoot(LibraryStorageCategory.DATABASE, databaseRoot),
            LibraryStorageRoot(LibraryStorageCategory.ARTICLE_SNAPSHOTS, File(files, "capture-snapshots")),
            LibraryStorageRoot(LibraryStorageCategory.OFFLINE_MEDIA, File(files, "sync-media")),
            LibraryStorageRoot(LibraryStorageCategory.ARTICLE_PREVIEWS, File(files, "article-previews")),
            LibraryStorageRoot(LibraryStorageCategory.SYNC_JOURNAL, File(files, "drive-v2")),
            LibraryStorageRoot(LibraryStorageCategory.APP_CACHE, app.cacheDir),
            LibraryStorageRoot(LibraryStorageCategory.PRIVATE_SETTINGS, sharedPreferences),
            LibraryStorageRoot(LibraryStorageCategory.NO_BACKUP, app.noBackupFilesDir),
            LibraryStorageRoot(
                LibraryStorageCategory.OTHER_PRIVATE_FILES,
                files,
                knownPrivateDirectories,
            ),
        )
        app.externalCacheDir?.let { external ->
            if (normalizedPath(external) != normalizedPath(app.cacheDir)) {
                roots += LibraryStorageRoot(LibraryStorageCategory.EXTERNAL_CACHE, external)
            }
        }
        return roots
    }

    fun scan(
        context: Context,
        maxEntriesPerRoot: Int = DEFAULT_MAX_ENTRIES_PER_ROOT,
    ): LibraryStorageInventorySnapshot = scan(roots(context), maxEntriesPerRoot)

    fun scan(
        roots: List<LibraryStorageRoot>,
        maxEntriesPerRoot: Int = DEFAULT_MAX_ENTRIES_PER_ROOT,
    ): LibraryStorageInventorySnapshot {
        require(maxEntriesPerRoot > 0)
        return LibraryStorageInventorySnapshot(
            categories = roots.map { scanRoot(it, maxEntriesPerRoot) },
        )
    }

    private fun scanRoot(root: LibraryStorageRoot, maxEntries: Int): LibraryStorageUsage {
        val path = normalizedPath(root.directory)
        val attributes = try {
            Files.readAttributes(path, BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS)
        } catch (_: NoSuchFileException) {
            return emptyUsage(root.category, rootExists = false)
        } catch (_: IOException) {
            return emptyUsage(root.category, rootExists = true, unreadableCount = 1L)
        } catch (_: SecurityException) {
            return emptyUsage(root.category, rootExists = true, unreadableCount = 1L)
        }

        if (attributes.isSymbolicLink) {
            return emptyUsage(root.category, rootExists = true, symlinkCount = 1L)
        }
        if (attributes.isRegularFile) {
            return LibraryStorageUsage(
                category = root.category,
                rootExists = true,
                bytes = attributes.size().coerceAtLeast(0L),
                fileCount = 1L,
                symlinkCount = 0L,
                unreadableCount = 0L,
                truncated = false,
            )
        }
        if (!attributes.isDirectory) {
            return emptyUsage(root.category, rootExists = true)
        }

        var visitedEntries = 0
        var bytes = 0L
        var files = 0L
        var symlinks = 0L
        var unreadable = 0L
        var truncated = false

        fun visitEntry(): Boolean {
            if (visitedEntries >= maxEntries) {
                truncated = true
                return false
            }
            visitedEntries += 1
            return true
        }

        val visitor = object : SimpleFileVisitor<Path>() {
            override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (isExcludedChild(dir, path, root.excludedChildNames)) {
                    return FileVisitResult.SKIP_SUBTREE
                }
                return if (visitEntry()) FileVisitResult.CONTINUE else FileVisitResult.TERMINATE
            }

            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (isExcludedChild(file, path, root.excludedChildNames)) return FileVisitResult.CONTINUE
                if (!visitEntry()) return FileVisitResult.TERMINATE
                when {
                    attrs.isSymbolicLink -> symlinks = saturatedAdd(symlinks, 1L)
                    attrs.isRegularFile -> {
                        files = saturatedAdd(files, 1L)
                        bytes = saturatedAdd(bytes, attrs.size().coerceAtLeast(0L))
                    }
                }
                return FileVisitResult.CONTINUE
            }

            override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult {
                if (isExcludedChild(file, path, root.excludedChildNames)) return FileVisitResult.CONTINUE
                if (!visitEntry()) return FileVisitResult.TERMINATE
                unreadable = saturatedAdd(unreadable, 1L)
                return FileVisitResult.CONTINUE
            }

            override fun postVisitDirectory(dir: Path, exc: IOException?): FileVisitResult {
                if (exc != null) unreadable = saturatedAdd(unreadable, 1L)
                return FileVisitResult.CONTINUE
            }
        }

        try {
            Files.walkFileTree(path, emptySet<FileVisitOption>(), Int.MAX_VALUE, visitor)
        } catch (_: IOException) {
            unreadable = saturatedAdd(unreadable, 1L)
        } catch (_: SecurityException) {
            unreadable = saturatedAdd(unreadable, 1L)
        }

        return LibraryStorageUsage(
            category = root.category,
            rootExists = true,
            bytes = bytes,
            fileCount = files,
            symlinkCount = symlinks,
            unreadableCount = unreadable,
            truncated = truncated,
        )
    }

    private fun isExcludedChild(path: Path, root: Path, excludedChildNames: Set<String>): Boolean =
        path != root && path.parent == root && path.fileName?.toString() in excludedChildNames

    private fun emptyUsage(
        category: LibraryStorageCategory,
        rootExists: Boolean,
        symlinkCount: Long = 0L,
        unreadableCount: Long = 0L,
    ) = LibraryStorageUsage(
        category = category,
        rootExists = rootExists,
        bytes = 0L,
        fileCount = 0L,
        symlinkCount = symlinkCount,
        unreadableCount = unreadableCount,
        truncated = false,
    )

    private fun normalizedPath(file: File): Path = file.toPath().toAbsolutePath().normalize()
}

private fun saturatedAdd(total: Long, value: Long): Long =
    if (value > 0L && total > Long.MAX_VALUE - value) Long.MAX_VALUE else total + value
