package com.felipeserver.nous_readitlater.processing

import com.felipeserver.nous_readitlater.data.ProcessingOutput
import com.felipeserver.nous_readitlater.data.ProcessorId
import com.prof18.klead.Klead
import com.prof18.klead.KleadOptions
import com.prof18.klead.KleadOutput

interface ArticleProcessor {
    val id: ProcessorId
    val version: String
    suspend fun process(html: String, sourceUrl: String): ProcessingOutput
}

class KleadProcessor : ArticleProcessor {
    override val id = ProcessorId.KLEAD
    override val version = "1.0.2"

    override suspend fun process(html: String, sourceUrl: String): ProcessingOutput {
        val result = Klead.parseHtml(
            html = html,
            url = sourceUrl,
            options = KleadOptions(outputs = setOf(KleadOutput.MARKDOWN)),
        )
        val markdown = result.content.requireMarkdown().trim()
        require(markdown.isNotBlank()) { "Klead não encontrou conteúdo para salvar." }
        return ProcessingOutput(
            markdown = markdown,
            title = result.metadata.title,
            author = result.metadata.author,
            excerpt = result.metadata.description,
        )
    }
}
