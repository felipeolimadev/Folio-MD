package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.markdown.State
import com.felipeserver.nous_readitlater.markdown.parseMarkdown
import org.intellij.markdown.ast.ASTNode
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class MarkdownSeparatorTest {

    private fun hasHorizontalRule(markdown: String): Boolean {
        val parsed = parseMarkdown(markdown)
        return if (parsed is State.Success) {
            hasHorizontalRuleNode(parsed.node, parsed.content)
        } else {
            false
        }
    }

    private fun hasHorizontalRuleNode(node: ASTNode, content: String): Boolean {
        val text = content.substring(node.startOffset, node.endOffset).trim()
        if (text.length >= 3 && text.all { it == '_' || it == '-' || it == '*' }) return true
        return node.children.any { hasHorizontalRuleNode(it, content) }
    }

    @Test
    fun tripleUnderscoreIsHorizontalRule() {
        assertTrue(hasHorizontalRule("___"))
    }

    @Test
    fun tripleDashIsHorizontalRule() {
        assertTrue(hasHorizontalRule("---"))
    }

    @Test
    fun tripleAsteriskIsHorizontalRule() {
        assertTrue(hasHorizontalRule("***"))
    }

    @Test
    fun htmlHrIsNotMarkdownSeparator() {
        // <hr> é um HTML tag, não um separador Markdown nativo; não deve ser detectado como tal
        assertTrue(!hasHorizontalRule("<hr>"))
    }

    @Test
    fun escapedUnderscoresAreNotHorizontalRule() {
        // \_\_\_ é escape literal; não deve ser detectado como horizontal rule
        assertTrue(!hasHorizontalRule("\\_\\_\\_"))
    }

    @Test
    fun underscoresInsideWordAreNotHorizontalRule() {
        if (hasHorizontalRule("texto_com_underscore")) {
            fail("underscores dentro de palavra não devem ser horizontal rule")
        }
    }

    @Test
    fun multipleUnderscoresInsideWordAreNotHorizontalRule() {
        if (hasHorizontalRule("foo__bar__baz")) {
            fail("underscores dentro de palavra não devem ser horizontal rule")
        }
    }
}
