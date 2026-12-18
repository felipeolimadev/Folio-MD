package com.felipeserver.nous_readitlater.markdown

import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.MarkdownParser

internal interface ReferenceLinkHandler {
    fun store(label: String, destination: String?)
    fun find(label: String): String
}
private class Links : ReferenceLinkHandler {
    private val values = mutableMapOf<String, String?>()
    override fun store(label: String, destination: String?) { values[label.trim().lowercase()] = destination }
    override fun find(label: String): String = values[label.trim().lowercase()].orEmpty()
}
internal sealed interface State {
    class Loading : State
    data class Error(val error: Throwable) : State
    data class Success(val node: ASTNode, val content: String, val linksLookedUp: Boolean, val referenceLinkHandler: ReferenceLinkHandler) : State
}

internal fun parseMarkdown(content: String, referenceLinkHandler: ReferenceLinkHandler = Links()): State = try {
    val root = MarkdownParser(GFMFlavourDescriptor()).buildMarkdownTreeFromString(content)
    fun walk(node: ASTNode) {
        if (node.type == MarkdownElementTypes.LINK_DEFINITION) {
            val label = node.children.firstOrNull { it.type == MarkdownElementTypes.LINK_LABEL }
            val destination = node.children.firstOrNull { it.type == MarkdownElementTypes.LINK_DESTINATION }
            if (label != null && destination != null) {
                referenceLinkHandler.store(content.substring(label.startOffset, label.endOffset).trim().removeSurrounding("[", "]"),
                    content.substring(destination.startOffset, destination.endOffset).trim().removeSurrounding("<", ">"))
            }
        }
        node.children.forEach(::walk)
    }
    walk(root)
    State.Success(root, content, true, referenceLinkHandler)
} catch (failure: Exception) {
    State.Error(failure)
}
