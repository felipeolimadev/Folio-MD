package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.markdown.State
import com.felipeserver.nous_readitlater.markdown.parseMarkdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ReaderNavigationContentTest {
    @Test fun headingsExposeUnicodeSafeAndDuplicateAwareFragmentTargets() {
        val markdown = """
            # Introdução

            [Ir à seção](#detalhes)

            ## Detalhes!

            Primeiro bloco.

            ## Detalhes!

            Segundo bloco.
        """.trimIndent()
        val navigation = navigation(markdown)

        assertNotNull(navigation.itemForAnchor("introducao"))
        val detailHeadings = navigation.headings.filter { it.title.startsWith("Detalhes") }.sortedBy { it.item }
        assertEquals(2, detailHeadings.size)
        assertEquals(detailHeadings[0].item, navigation.itemForAnchor("detalhes"))
        assertEquals(detailHeadings[1].item, navigation.itemForAnchor("detalhes-1"))
    }

    @Test fun htmlIdAndNameAttributesBecomeInternalTargets() {
        val markdown = """
            # Article

            <a id="custom-anchor"></a>
            <a name='legacy-anchor'></a>

            Target content.
        """.trimIndent()
        val navigation = navigation(markdown)

        assertNotNull(navigation.itemForAnchor("custom-anchor"))
        assertNotNull(navigation.itemForAnchor("legacy-anchor"))
    }

    @Test fun footnoteTargetAndBacklinksResolveToTheirOriginalBlocks() {
        val expanded = ReaderInternalLinks.promoteFragmentLinks(
            ReaderFootnotes.expand(
                """
                    # Article

                    Body[^note] and another [^note].

                    [^note]: Footnote detail.
                """.trimIndent(),
            ),
        )
        val navigation = navigation(expanded)
        val sourceItem = navigation.itemForAnchor("folio-footnote-ref-1-1")
        val secondSourceItem = navigation.itemForAnchor("folio-footnote-ref-1-2")
        val footnoteItem = navigation.itemForAnchor("nota-1")

        assertNotNull(sourceItem)
        assertEquals(sourceItem, secondSourceItem)
        assertNotNull(footnoteItem)
        assertNotEquals(sourceItem, footnoteItem)
    }

    private fun navigation(markdown: String): ReaderNavigationContent {
        val parsed = parseMarkdown(markdown)
        return readerNavigationContent(parsed as State.Success)
    }
}
