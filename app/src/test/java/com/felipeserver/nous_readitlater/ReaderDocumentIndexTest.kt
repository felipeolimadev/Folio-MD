package com.felipeserver.nous_readitlater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderDocumentIndexTest {
    @Test fun itemAtFractionPreservesBlockBoundariesAndSpecialFractions() {
        val index = ReaderDocumentIndex(
            identity = "document",
            sourceLength = 30,
            blocks = listOf(
                ReaderBlockRange(0, 10),
                ReaderBlockRange(10, 20),
                ReaderBlockRange(20, 30),
            ),
        )

        assertEquals(0, index.itemAtFraction(0f))
        assertEquals(1, index.itemAtFraction(0.1f))
        assertEquals(2, index.itemAtFraction(10f / 30f))
        assertEquals(3, index.itemAtFraction(0.99f))
        assertEquals(4, index.itemAtFraction(1f))
        assertEquals(0, index.itemAtFraction(Float.NaN))
        assertEquals(0, index.itemAtFraction(Float.POSITIVE_INFINITY))
        assertEquals(0, index.itemAtFraction(-0.5f))
    }

    @Test fun emptyDocumentAlwaysMapsToHeader() {
        val index = ReaderDocumentIndex("empty", 0, emptyList())

        assertEquals(0, index.itemAtFraction(0f))
        assertEquals(0, index.itemAtFraction(0.5f))
        assertEquals(0, index.itemAtFraction(1f))
    }

    @Test fun largeDocumentLookupUsesLogarithmicNumberOfBlockReads() {
        val blocks = CountingBlockList(size = 100_000)
        val index = ReaderDocumentIndex(
            identity = "large-document",
            sourceLength = blocks.size * 10,
            blocks = blocks,
        )

        assertEquals(75_001, index.itemAtFraction(0.75f))
        assertTrue("Expected logarithmic lookup, got ${blocks.reads} reads", blocks.reads <= 18)
    }

    private class CountingBlockList(override val size: Int) : AbstractList<ReaderBlockRange>() {
        var reads = 0
            private set

        override fun get(index: Int): ReaderBlockRange {
            reads++
            return ReaderBlockRange(index * 10, (index + 1) * 10)
        }
    }
}
