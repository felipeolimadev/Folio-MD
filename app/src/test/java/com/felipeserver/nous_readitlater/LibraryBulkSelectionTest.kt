package com.felipeserver.nous_readitlater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import org.junit.Test

class LibraryBulkSelectionTest {
    @Test fun startsEmptyAndIndividualToggleEntersAndLeavesSelectionMode() {
        val empty = LibraryBulkSelectionState.Empty
        assertFalse(empty.isActive)
        assertEquals(0, empty.selectedCount)

        val selected = empty.toggle("article-a")
        assertTrue(selected.isActive)
        assertTrue(selected.contains("article-a"))
        assertEquals(1, selected.selectedCount)

        val cleared = selected.toggle("article-a")
        assertFalse(cleared.isActive)
        assertTrue(cleared.selectedIds.isEmpty())
    }

    @Test fun selectVisibleAddsDistinctIdsWithoutDroppingHiddenSelections() {
        val state = LibraryBulkSelectionState.of(listOf("hidden", "visible-a"))

        val next = state.selectVisible(listOf("visible-a", "visible-b", "visible-b"))

        assertEquals(listOf("hidden", "visible-a", "visible-b"), next.selectedIds.toList())
    }

    @Test fun toggleVisibleSelectsAllWhenPartiallySelectedAndPreservesHiddenIds() {
        val state = LibraryBulkSelectionState.of(listOf("hidden", "visible-a"))

        val next = state.toggleVisible(listOf("visible-a", "visible-b"))

        assertEquals(setOf("hidden", "visible-a", "visible-b"), next.selectedIds)
    }

    @Test fun toggleVisibleDeselectsOnlyVisibleIdsWhenAllAreSelected() {
        val state = LibraryBulkSelectionState.of(listOf("hidden", "visible-a", "visible-b"))

        val next = state.toggleVisible(listOf("visible-a", "visible-b"))

        assertEquals(setOf("hidden"), next.selectedIds)
        assertTrue(next.isActive)
    }

    @Test fun emptyVisibleSetIsANoOp() {
        val state = LibraryBulkSelectionState.of(listOf("article-a"))

        assertSame(state, state.toggleVisible(emptyList()))
        assertSame(state, state.selectVisible(emptyList()))
    }

    @Test fun retainAvailablePrunesDeletedIdsAndKeepsSurvivorOrder() {
        val state = LibraryBulkSelectionState.of(listOf("article-c", "deleted", "article-a", "article-b"))

        val next = state.retainAvailable(listOf("article-a", "article-b", "article-c"))

        assertEquals(listOf("article-c", "article-a", "article-b"), next.selectedIds.toList())
    }

    @Test fun bulkInputsIgnoreBlankIdsAndFactoryDeduplicates() {
        val state = LibraryBulkSelectionState.of(listOf("", "article-a", "article-a", "  "))

        assertEquals(setOf("article-a"), state.selectedIds)
        assertEquals(setOf("article-a", "article-b"), state.selectVisible(listOf("", "article-b")).selectedIds)
    }

    @Test fun factoryCopiesItsInputAndRepeatedSelectVisibleIsANoOp() {
        val input = linkedSetOf("article-a")
        val state = LibraryBulkSelectionState.of(input)
        input += "article-b"

        assertEquals(setOf("article-a"), state.selectedIds)
        assertSame(state, state.selectVisible(listOf("article-a", "article-a")))
    }

    @Test fun exposedSelectionCannotBeMutatedThroughACollectionCast() {
        val state = LibraryBulkSelectionState.of(listOf("article-a", "article-b"))

        assertThrows(UnsupportedOperationException::class.java) {
            @Suppress("UNCHECKED_CAST")
            (state.selectedIds as MutableSet<String>).add("article-c")
        }
        assertEquals(setOf("article-a", "article-b"), state.selectedIds)
    }

    @Test fun individualToggleRejectsBlankId() {
        assertThrows(IllegalArgumentException::class.java) {
            LibraryBulkSelectionState.Empty.toggle("  ")
        }
    }

    @Test fun batchRunnerContinuesAfterFailureAndReturnsOrderedPerItemResults() = runBlocking {
        val attempted = mutableListOf<String>()

        val result = executeLibraryBulkOperation(listOf("a", "b", "a", "c", "")) { id ->
            attempted += id
            if (id == "b") error("internal failure must not leak into the result")
        }

        assertEquals(listOf("a", "b", "c"), attempted)
        assertEquals(listOf("a", "c"), result.successfulIds)
        assertEquals(listOf("b"), result.failedIds)
        assertEquals(3, result.totalCount)
        assertFalse(result.isComplete)
    }

    @Test fun failedItemsCanBeRetriedWithoutRepeatingSuccessfulItems() = runBlocking {
        var shouldFail = true
        val first = executeLibraryBulkOperation(listOf("a", "b")) { id ->
            if (id == "b" && shouldFail) error("temporary failure")
        }
        shouldFail = false

        val retry = executeLibraryBulkOperation(first.failedIds) { }

        assertEquals(listOf("a"), first.successfulIds)
        assertEquals(listOf("b"), retry.successfulIds)
        assertTrue(retry.isComplete)
    }

    @Test fun progressCheckpointReportsEveryOutcomeAndCanBePersistedPerItem() = runBlocking {
        val checkpoints = mutableListOf<LibraryBulkOperationProgress>()

        val result = executeLibraryBulkOperation(
            articleIds = listOf("a", "b", "a", "c"),
            operation = { id -> if (id == "b") error("temporary failure") },
            onProgress = { checkpoints += it },
        )

        assertEquals(listOf(1, 2, 3), checkpoints.map { it.completedCount })
        assertEquals(listOf(3, 3, 3), checkpoints.map { it.totalCount })
        assertEquals(listOf(2, 1, 0), checkpoints.map { it.remainingCount })
        assertEquals(listOf("a", "b", "c"), checkpoints.map { it.outcome.articleId })
        assertEquals(listOf(true, false, true), checkpoints.map { it.outcome.succeeded })
        assertEquals(listOf("b"), result.failedIds)
    }

    @Test fun operationsAndProgressCheckpointsStaySerializedInInputOrder() = runBlocking {
        val events = mutableListOf<String>()

        val result = executeLibraryBulkOperation(
            articleIds = listOf("a", "b", "c"),
            operation = { id ->
                events += "start:$id"
                yield()
                events += "finish:$id"
            },
            onProgress = { events += "checkpoint:" + it.outcome.articleId },
        )

        assertTrue(result.isComplete)
        assertEquals(
            listOf(
                "start:a", "finish:a", "checkpoint:a",
                "start:b", "finish:b", "checkpoint:b",
                "start:c", "finish:c", "checkpoint:c",
            ),
            events,
        )
    }

    @Test fun checkpointFailurePropagatesInsteadOfBeingCountedAsItemFailure() = runBlocking {
        val checkpointFailure = IllegalStateException("cannot persist progress")
        val attempted = mutableListOf<String>()

        val thrown = runCatching {
            executeLibraryBulkOperation(
                articleIds = listOf("a", "b"),
                operation = { attempted += it },
                onProgress = { throw checkpointFailure },
            )
        }.exceptionOrNull()

        assertTrue(thrown is IllegalStateException)
        assertEquals(checkpointFailure.message, thrown?.message)
        assertEquals(listOf("a"), attempted)
    }

    @Test fun cancellationAfterCompletedItemKeepsItsCheckpointBeforePropagating() = runBlocking {
        val cancellation = CancellationException("stop after first item")
        val checkpoints = mutableListOf<LibraryBulkOperationProgress>()
        val attempted = mutableListOf<String>()

        val thrown = runCatching {
            executeLibraryBulkOperation(
                articleIds = listOf("a", "b", "c"),
                operation = {
                    attempted += it
                    if (it == "b") throw cancellation
                },
                onProgress = { checkpoints += it },
            )
        }.exceptionOrNull()

        assertSame(cancellation, thrown)
        assertEquals(listOf("a", "b"), attempted)
        assertEquals(listOf("a"), checkpoints.map { it.outcome.articleId })
        assertEquals(1, checkpoints.single().completedCount)
        assertEquals(2, checkpoints.single().remainingCount)
    }

    @Test fun cancellationRequestedAfterOperationStillRunsItsCheckpoint() = runBlocking {
        val batchJob = Job()
        val checkpoints = mutableListOf<LibraryBulkOperationProgress>()
        val cancellation = CancellationException("cancel after commit")

        val thrown = runCatching {
            withContext(batchJob) {
                executeLibraryBulkOperation(
                    articleIds = listOf("a", "b"),
                    operation = { id ->
                        if (id == "a") batchJob.cancel(cancellation)
                    },
                    onProgress = { checkpoints += it },
                )
            }
        }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
        assertEquals(listOf("a"), checkpoints.map { it.outcome.articleId })
        assertEquals(1, checkpoints.single().completedCount)
        batchJob.cancel()
    }

    @Test fun resultCollectionsCannotBeMutatedByCallers() = runBlocking {
        val result = executeLibraryBulkOperation(listOf("a")) { }

        assertThrows(UnsupportedOperationException::class.java) {
            @Suppress("UNCHECKED_CAST")
            (result.items as MutableList<LibraryBulkItemOutcome>).clear()
        }
        assertThrows(UnsupportedOperationException::class.java) {
            @Suppress("UNCHECKED_CAST")
            (result.successfulIds as MutableList<String>).clear()
        }
        assertEquals(listOf("a"), result.successfulIds)
    }

    @Test fun largeSelectionAndBatchRemainOrderedWithoutDuplicateWork() = runBlocking {
        val ids = (0 until 10_000).map { "article-$it" } + "article-0"
        val state = LibraryBulkSelectionState.of(ids)
        val attempted = mutableListOf<String>()

        val result = executeLibraryBulkOperation(state.selectedIds) { attempted += it }

        assertEquals(10_000, state.selectedCount)
        assertEquals(10_000, result.totalCount)
        assertEquals("article-0", attempted.first())
        assertEquals("article-9999", attempted.last())
        assertTrue(result.isComplete)
    }

    @Test fun cancellationIsPropagatedInsteadOfBeingRecordedAsAnItemFailure() = runBlocking {
        val cancellation = CancellationException("cancel batch")
        val attempted = mutableListOf<String>()

        val thrown = runCatching {
            executeLibraryBulkOperation(listOf("a", "b", "c")) { id ->
                attempted += id
                if (id == "b") throw cancellation
            }
        }.exceptionOrNull()

        assertSame(cancellation, thrown)
        assertEquals(listOf("a", "b"), attempted)
    }

    @Test fun emptyBatchCompletesWithoutCallingOperation() = runBlocking {
        var calls = 0

        val result = executeLibraryBulkOperation(emptyList()) { calls++ }

        assertEquals(0, calls)
        assertEquals(0, result.totalCount)
        assertTrue(result.isComplete)
    }

    @Test fun clearIsIdempotentAndReturnsSharedEmptyState() {
        val state = LibraryBulkSelectionState.of(listOf("article-a", "article-b"))

        assertSame(LibraryBulkSelectionState.Empty, state.clear())
        assertSame(LibraryBulkSelectionState.Empty, LibraryBulkSelectionState.Empty.clear())
    }
}
