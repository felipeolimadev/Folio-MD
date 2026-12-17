package com.felipeserver.nous_readitlater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderFootnotesTest {
    @Test fun expandsReferencedDefinitionsAndBuildsReturnLinksWithoutTouchingCode() {
        val markdown = listOf(
            "# Article",
            "",
            "A note[^source] and another reference[^source]. Inline `[^source]` stays code.",
            "Multiline `code span starts here",
            "[^source]` remains code too.",
            "",
            "    [^source]: indented code is not a definition",
            "~~~md",
            "[^source]: fenced code is not a definition",
            "[^source]",
            "~~~",
            "",
            "[^source]: First line",
            "    continued detail.",
        ).joinToString("\n")

        val expanded = ReaderFootnotes.expand(markdown)

        assertEquals(2, "[1](#nota-1)".toRegex().findAll(expanded).count())
        assertTrue(expanded.contains("`[^source]` stays code"))
        assertTrue(expanded.contains("[^source]` remains code too."))
        assertTrue(expanded.contains("~~~md\n[^source]: fenced code is not a definition\n[^source]\n~~~"))
        assertTrue(expanded.contains("#### Nota 1\n\nFirst line\ncontinued detail."))
        assertTrue(expanded.contains("[↩ Voltar](#folio-footnote-ref-1-1)"))
        assertTrue(expanded.contains("[↩ Voltar](#folio-footnote-ref-1-2)"))
        assertFalse(expanded.contains("\n[^source]: First line"))
    }

    @Test fun unresolvedReferencesAndUnreferencedDefinitionsRemainUnexpanded() {
        val markdown = "Text [^missing].\n\n[^unused]: Unused definition."

        assertEquals(markdown, ReaderFootnotes.expand(markdown))
    }

    @Test fun firstDefinitionWinsAndLabelsAreNormalized() {
        val markdown = "Text[^ Note   A ].\n\n[^note a]: First.\n[^NOTE A]: Second."

        val expanded = ReaderFootnotes.expand(markdown)

        assertTrue(expanded.contains("First."))
        assertFalse(expanded.contains("Second."))
        assertTrue(expanded.contains("[1](#nota-1)"))
    }
}
