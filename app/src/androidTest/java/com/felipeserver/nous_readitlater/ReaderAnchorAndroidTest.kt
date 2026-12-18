package com.felipeserver.nous_readitlater

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.felipeserver.nous_readitlater.markdown.State
import com.felipeserver.nous_readitlater.markdown.parseMarkdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReaderAnchorAndroidTest {
    @Test
    fun explicitHeadingAnchorCompilesAndResolvesOnAndroid() {
        val state = parseMarkdown("# Seção {#custom-anchor}\n\nTexto.") as State.Success
        val navigation = readerNavigationContent(state)
        val heading = navigation.headings.single()
        assertEquals("Seção", heading.title)
        assertNotNull(navigation.itemForAnchor("custom-anchor"))
        assertEquals(heading.item, navigation.itemForAnchor("custom-anchor"))
    }
}
