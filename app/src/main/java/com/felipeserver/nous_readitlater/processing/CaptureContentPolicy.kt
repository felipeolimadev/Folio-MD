package com.felipeserver.nous_readitlater.processing

import java.util.Locale

internal enum class CaptureRejection {
    EmptyBody, BrowserRequired, AccessRequired
}

internal class CaptureRejectedException(val reason: CaptureRejection) : IllegalArgumentException(
    when (reason) {
        CaptureRejection.EmptyBody -> "O site não retornou um corpo legível. Abra o original no navegador."
        CaptureRejection.BrowserRequired -> "A página precisa do navegador. Abra o original e, se disponível, compartilhe o texto selecionado."
        CaptureRejection.AccessRequired -> "O site exige acesso pelo navegador. Abra o original respeitando as restrições do site."
    }
)

/**
 * Reject unmistakable empty extraction results, not short articles.
 * This is deliberately not a paywall detector or a completeness guarantee.
 */
internal object CaptureContentPolicy {
    private val heading = Regex("""^ {0,3}#{1,6}[ \t]+(.+?)[ \t]*#*[ \t]*$""")
    private val whitespace = Regex("""\s+""")
    private val browserMessages = setOf(
        "loading", "loading content", "please wait", "carregando", "carregando conteúdo",
        "aguarde", "please enable javascript to continue",
        "you need to enable javascript to run this app",
        "enable javascript to continue", "ative o javascript para continuar",
    )
    private val accessMessages = setOf(
        "checking your browser before accessing", "access denied", "acesso negado",
        "just a moment", "verify you are human", "verifique se você é humano",
    )

    fun requireReadable(markdown: String, title: String?) {
        if (markdown.isBlank()) throw CaptureRejectedException(CaptureRejection.EmptyBody)
        // Restrict these heuristics to small outputs; don't inspect or strip
        // actual article bodies, code, tables, media or lengthy excerpts.
        if (markdown.length > 1024) return
        val lines = markdown.lineSequence().map(String::trim).filter(String::isNotBlank).toList()
        val normalizedTitle = title?.let(::normalize).orEmpty()
        val withoutTitle = if (lines.size > 1 && normalizedTitle.isNotBlank() &&
            heading.matchEntire(lines.first())?.groupValues?.get(1)?.let(::normalize) == normalizedTitle) {
            lines.drop(1)
        } else lines
        if (withoutTitle.size == 1) {
            val line = withoutTitle.single()
            val headingText = heading.matchEntire(line)?.groupValues?.get(1)
            val value = normalize(headingText ?: line)
            if (value in accessMessages) throw CaptureRejectedException(CaptureRejection.AccessRequired)
            if (value in browserMessages) throw CaptureRejectedException(CaptureRejection.BrowserRequired)
            if (headingText != null && normalizedTitle.isNotBlank() && value == normalizedTitle)
                throw CaptureRejectedException(CaptureRejection.EmptyBody)
        }
    }

    private fun normalize(value: String): String = value.trim()
        .lowercase(Locale.ROOT).replace(whitespace, " ").trimEnd('.', '!', '…', ':').trim()
}
