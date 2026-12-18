package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.markdown.isHorizontalRuleText
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownSeparatorTest {
    @Test fun tripleUnderscoreIsHorizontalRule() {
        assertTrue(isHorizontalRuleText("___"))
    }

    @Test fun tripleDashIsHorizontalRule() {
        assertTrue(isHorizontalRuleText("---"))
    }

    @Test fun tripleAsteriskIsHorizontalRule() {
        assertTrue(isHorizontalRuleText("***"))
    }

    @Test fun htmlHrIsNotMarkdownSeparator() {
        assertFalse(isHorizontalRuleText("<hr>"))
    }

    @Test fun escapedUnderscoresAreNotHorizontalRule() {
        assertFalse(isHorizontalRuleText("\\_\\_\\_"))
    }

    @Test fun underscoresInsideWordAreNotHorizontalRule() {
        assertFalse(isHorizontalRuleText("texto_com_underscore"))
    }

    @Test fun multipleUnderscoresInsideWordAreNotHorizontalRule() {
        assertFalse(isHorizontalRuleText("foo__bar__baz"))
    }

    @Test fun mixedMarkerCharactersAreNotASeparator() {
        assertFalse(isHorizontalRuleText("_-*"))
        assertFalse(isHorizontalRuleText("__-"))
        assertFalse(isHorizontalRuleText("***_"))
    }

    @Test fun whitespaceSeparatedUniformMarkersAreASeparator() {
        assertTrue(isHorizontalRuleText("_ _ _"))
        assertTrue(isHorizontalRuleText("- - -"))
        assertTrue(isHorizontalRuleText("* * *"))
    }

    @Test fun codeAndEscapedMarkersAreNotASeparator() {
        assertFalse(isHorizontalRuleText("\\_\\_\\_"))
        assertFalse(isHorizontalRuleText("`___`"))
        assertFalse(isHorizontalRuleText("```md\n___\n```"))
    }

}
