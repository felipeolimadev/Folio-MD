package com.felipeserver.nous_readitlater.sync

import java.io.File
import java.io.IOException
import java.nio.file.DirectoryIteratorException
import java.nio.file.Files
import java.util.PriorityQueue

internal data class BoundedFilePage(val files: List<File>, val hasMore: Boolean)

/**
 * Selects a bounded page while scanning a directory without materializing its
 * complete File array. The scan remains O(n); retained memory is O(limit).
 */
internal object BoundedDirectoryPage {
    private const val MAX_PAGE_SIZE = 256

    fun after(
        directory: File,
        cursor: String,
        limit: Int,
        include: (String) -> Boolean,
    ): BoundedFilePage? = select(
        directory = directory,
        limit = limit,
        include = { file -> file.name > cursor && include(file.name) },
        comparator = compareBy<File> { it.name },
    )

    fun oldest(
        directory: File,
        limit: Int,
        include: (String) -> Boolean,
    ): BoundedFilePage? = select(
        directory = directory,
        limit = limit,
        include = { file -> include(file.name) },
        comparator = compareBy<File> { it.lastModified() }.thenBy { it.name },
    )

    private fun select(
        directory: File,
        limit: Int,
        include: (File) -> Boolean,
        comparator: Comparator<File>,
    ): BoundedFilePage? {
        require(limit in 1..MAX_PAGE_SIZE)
        if (!directory.isDirectory) return BoundedFilePage(emptyList(), hasMore = false)
        return try {
            val selected = PriorityQueue<File>(limit + 1, comparator.reversed())
            var hasMore = false
            Files.newDirectoryStream(directory.toPath()).use { entries ->
                for (entry in entries) {
                    val file = entry.toFile()
                    if (!file.isFile || !include(file)) continue
                    if (selected.size < limit) {
                        selected.add(file)
                    } else {
                        hasMore = true
                        if (comparator.compare(file, selected.peek()) < 0) {
                            selected.poll()
                            selected.add(file)
                        }
                    }
                }
            }
            BoundedFilePage(selected.toList().sortedWith(comparator), hasMore)
        } catch (_: IOException) {
            null
        } catch (_: DirectoryIteratorException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }
}
