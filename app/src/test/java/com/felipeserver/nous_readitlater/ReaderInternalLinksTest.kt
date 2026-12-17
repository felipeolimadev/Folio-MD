package com.felipeserver.nous_readitlater

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderInternalLinksTest {
    @Test fun promotesMarkdownReferenceAndHtmlFragmentLinksOnlyInRenderedCopy() {
        val markdown = listOf(
            "[heading](#details)",
            "[angle](<#section>)",
            "[reference][section]",
            "[section]: #reference-target",
            "[angle-section]: <#angle-target>",
            "<a href=\"#html-target\">HTML link</a>",
            "[external](https://example.com/article#section)",
        ).joinToString("\n")

        val rendered = ReaderInternalLinks.promoteFragmentLinks(markdown)

        assertTrue(rendered.contains("[heading](https://folio.invalid/#details)"))
        assertTrue(rendered.contains("[angle](<https://folio.invalid/#section>)"))
        assertTrue(rendered.lineSequence().contains("[section]: https://folio.invalid/#reference-target"))
        assertTrue(rendered.lineSequence().contains("[angle-section]: <https://folio.invalid/#angle-target>"))
        assertTrue(rendered.contains("href=\"https://folio.invalid/#html-target\""))
        assertTrue(rendered.contains("[external](https://example.com/article#section)"))
        assertFalse(markdown.contains("folio.invalid"))
    }

    @Test fun fencedIndentedAndInlineCodeDestinationsRemainUntouched() {
        val markdown = listOf(
            "`[inline](#inline)`",
            "Multiline `code span starts",
            "[multiline](#code)`",
            "~~~md",
            "[fenced](#fenced)",
            "~~~",
            "    [indented](#indented)",
            "[normal](#normal)",
        ).joinToString("\n")

        val rendered = ReaderInternalLinks.promoteFragmentLinks(markdown)

        assertTrue(rendered.contains("`[inline](#inline)`"))
        assertTrue(rendered.contains("[multiline](#code)`"))
        assertTrue(rendered.contains("~~~md\n[fenced](#fenced)\n~~~"))
        assertTrue(rendered.contains("    [indented](#indented)"))
        assertTrue(rendered.contains("[normal](https://folio.invalid/#normal)"))
    }
}
