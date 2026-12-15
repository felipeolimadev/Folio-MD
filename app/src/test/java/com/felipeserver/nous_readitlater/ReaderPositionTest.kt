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
    @Test fun decorativeSvgRemovedWithoutLosingQuoteOrCode() {
        val svg = "<svg viewBox=\"0 0 22 14\"><title>double quotation mark</title><path d=\"M0 0\"/></svg>"
        assertEquals("Before\n\n\n\n> Quotation", stripInlineSvg("Before\n\n" + svg + "\n\n> Quotation"))
        val literal = "```xml\n" + svg + "\n```"
        assertEquals(literal, stripInlineSvg(literal))
        assertEquals("Diagram", stripInlineSvg("<svg><title>Diagram</title><path/></svg>"))
    }
}
