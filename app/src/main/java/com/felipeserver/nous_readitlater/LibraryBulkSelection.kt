package com.felipeserver.nous_readitlater

import java.util.Collections
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Immutable selection for batch operations in the library.
 *
 * Visible-list operations affect only the IDs supplied by the current filter/page;
 * selections outside that visible set remain selected until explicitly cleared or
 * pruned against the complete set of existing article IDs.
 */
internal class LibraryBulkSelectionState private constructor(
    selectedIds: Iterable<String>,
) {
    val selectedIds: Set<String> = Collections.unmodifiableSet(
        selectedIds.asSequence()
            .filter(String::isNotBlank)
            .toCollection(LinkedHashSet()),
    )

    val selectedCount: Int get() = selectedIds.size
    val isActive: Boolean get() = selectedIds.isNotEmpty()

    fun contains(articleId: String): Boolean = articleId in selectedIds

    fun toggle(articleId: String): LibraryBulkSelectionState {
        require(articleId.isNotBlank()) { "Article ID must not be blank." }
        val next = LinkedHashSet(selectedIds)
        if (!next.add(articleId)) next.remove(articleId)
        return from(next)
    }

    fun selectVisible(articleIds: Iterable<String>): LibraryBulkSelectionState {
        val additions = articleIds.asSequence()
            .filter(String::isNotBlank)
            .toCollection(LinkedHashSet())
        if (additions.all(selectedIds::contains)) return this
        val next = LinkedHashSet(selectedIds)
        next.addAll(additions)
        return from(next)
    }

    /**
     * Selects all visible IDs when at least one is missing; otherwise deselects
     * only the visible IDs. Hidden selections are never discarded implicitly.
     */
    fun toggleVisible(articleIds: Iterable<String>): LibraryBulkSelectionState {
        val visible = articleIds.asSequence()
            .filter(String::isNotBlank)
            .toCollection(LinkedHashSet())
        if (visible.isEmpty()) return this

        val next = LinkedHashSet(selectedIds)
        if (visible.all(next::contains)) {
            next.removeAll(visible)
        } else {
            next.addAll(visible)
        }
        return from(next)
    }

    /** Removes IDs that no longer exist, without changing the order of survivors. */
    fun retainAvailable(articleIds: Iterable<String>): LibraryBulkSelectionState {
        val available = articleIds.asSequence()
            .filter(String::isNotBlank)
            .toHashSet()
        if (selectedIds.all(available::contains)) return this
        return from(selectedIds.filter(available::contains))
    }

    fun clear(): LibraryBulkSelectionState =
        if (selectedIds.isEmpty()) this else Empty

    private fun from(ids: Iterable<String>): LibraryBulkSelectionState {
        val normalized = ids.asSequence()
            .filter(String::isNotBlank)
            .toCollection(LinkedHashSet())
        return if (normalized.isEmpty()) Empty else LibraryBulkSelectionState(normalized)
    }

    override fun equals(other: Any?): Boolean =
        other is LibraryBulkSelectionState && selectedIds == other.selectedIds

    override fun hashCode(): Int = selectedIds.hashCode()

    override fun toString(): String = "LibraryBulkSelectionState(selectedCount=$selectedCount)"

    companion object {
        val Empty = LibraryBulkSelectionState(emptyList())

        fun of(articleIds: Iterable<String>): LibraryBulkSelectionState =
            Empty.from(articleIds)
    }
}

internal data class LibraryBulkItemOutcome(
    val articleId: String,
    val succeeded: Boolean,
)

internal data class LibraryBulkOperationProgress(
    val completedCount: Int,
    val totalCount: Int,
    val outcome: LibraryBulkItemOutcome,
) {
    val remainingCount: Int get() = (totalCount - completedCount).coerceAtLeast(0)
}

/** Immutable per-item outcomes; IDs and order are preserved for safe retry. */
internal class LibraryBulkOperationResult(items: Iterable<LibraryBulkItemOutcome>) {
    val items: List<LibraryBulkItemOutcome> =
        Collections.unmodifiableList(items.toList())

    val successfulIds: List<String> = Collections.unmodifiableList(
        this.items.filter { it.succeeded }.map { it.articleId },
    )
    val failedIds: List<String> = Collections.unmodifiableList(
        this.items.filterNot { it.succeeded }.map { it.articleId },
    )
    val totalCount: Int get() = items.size
    val isComplete: Boolean get() = failedIds.isEmpty()
}

/**
 * Executes idempotent per-article operations sequentially and records every outcome.
 *
 * Failures from an individual operation do not prevent later items from running.
 * [onProgress] is a per-item checkpoint hook: persist its outcome so cancellation
 * can resume from IDs that have not yet been reported. The hook runs in a short
 * NonCancellable section after each item, ensuring a completed operation is not
 * lost merely because cancellation arrived between the operation and checkpoint.
 * A checkpoint failure is infrastructure failure and propagates; it is never
 * misreported as an item failure. Callers may retry [LibraryBulkOperationResult.failedIds].
 */
internal suspend fun executeLibraryBulkOperation(
    articleIds: Iterable<String>,
    onProgress: (suspend (LibraryBulkOperationProgress) -> Unit)? = null,
    operation: suspend (articleId: String) -> Unit,
): LibraryBulkOperationResult {
    val ids = articleIds.asSequence()
        .filter(String::isNotBlank)
        .toCollection(LinkedHashSet())
    val outcomes = ArrayList<LibraryBulkItemOutcome>(ids.size)
    val context = currentCoroutineContext()
    for (articleId in ids) {
        context.ensureActive()
        val outcome = try {
            operation(articleId)
            LibraryBulkItemOutcome(articleId, succeeded = true)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            LibraryBulkItemOutcome(articleId, succeeded = false)
        }
        outcomes += outcome
        if (onProgress != null) {
            val progress = LibraryBulkOperationProgress(
                completedCount = outcomes.size,
                totalCount = ids.size,
                outcome = outcome,
            )
            withContext(NonCancellable) {
                onProgress(progress)
            }
        }
        context.ensureActive()
    }
    return LibraryBulkOperationResult(outcomes)
}
