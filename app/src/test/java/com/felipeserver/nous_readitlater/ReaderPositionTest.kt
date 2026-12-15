package com.felipeserver.nous_readitlater

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ReaderPositionTest {
    @Test fun maximumNeverDecreases() {
        assertEquals(.64f, maximumReadProgress(.64f, .20f), 0f)
        assertEquals(.82f, maximumReadProgress(.64f, .82f), 0f)
        assertEquals(1f, maximumReadProgress(.64f, 2f), 0f)
    }
    @Test fun exactOffsetSurvivesReopenAndBackwardScroll() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val store = ReaderPositionStore(context)
        store.setActiveArticle("a")
        store.save("a", ReaderPosition(849, 2000, "layout"))
        store.save("a", ReaderPosition(317, 2000, "layout"))
        val reopened = ReaderPositionStore(context)
        assertEquals("a", reopened.activeArticle())
        assertEquals(317, reopened.load("a")!!.target(2000, "layout"))
        assertEquals(634, reopened.load("a")!!.target(4000, "changed"))
        assertNull(reopened.load("b"))
        reopened.setActiveArticle(null)
        assertNull(store.activeArticle())
    }
    @Test fun lazyPositionUsesExactAnchorAndMigratesAcrossLayoutOrContentChanges() {
        val index = ReaderDocumentIndex("doc-v1", 1000, listOf(
            ReaderBlockRange(0, 100), ReaderBlockRange(100, 400), ReaderBlockRange(400, 1000),
        ))
        assertEquals(5, index.itemCount)
        assertEquals(.25f, index.fractionAt(2, 100, 200), .001f)
        assertEquals(2, index.itemAtFraction(.25f))
        assertEquals(4, index.itemAtFraction(1f))
        val saved = LazyReaderPosition("doc-v1", "layout", 2, 100, .25f)
        assertEquals(2 to 100, saved.target(index, "layout"))
        assertEquals(2 to 0, saved.target(index, "other-layout"))
        val changed = ReaderDocumentIndex("doc-v2", 1000, listOf(ReaderBlockRange(0, 1000)))
        assertEquals(1 to 0, saved.target(changed, "layout"))
    }

    @Test fun lazyAnchorSurvivesReopenWithoutOverwritingLegacyPosition() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val store = ReaderPositionStore(context)
        val legacy = ReaderPosition(500, 2000, "old")
        val position = LazyReaderPosition("doc", "layout", 7, 30, .25f)
        store.save("lazy-test", legacy)
        store.saveLazy("lazy-test", position)
        val reopened = ReaderPositionStore(context)
        assertEquals(position, reopened.loadLazy("lazy-test"))
        assertEquals(legacy, reopened.load("lazy-test"))
    }
    @Test fun decorativeSvgRemovedWithoutLosingQuoteOrCode() {
        val svg = "<svg viewBox=\"0 0 22 14\"><title>double quotation mark</title><path d=\"M0 0\"/></svg>"
        assertEquals("Before\n\n\n\n> Quotation", stripInlineSvg("Before\n\n" + svg + "\n\n> Quotation"))
        val literal = "```xml\n" + svg + "\n```"
        assertEquals(literal, stripInlineSvg(literal))
        assertEquals("Diagram", stripInlineSvg("<svg><title>Diagram</title><path/></svg>"))
    }
}
