package com.felipeserver.nous_readitlater

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.felipeserver.nous_readitlater.processing.KleadProcessor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArticleProcessorSmokeTest {
    private val html = """
        <!doctype html><html><head><title>Practical Reading</title></head><body>
        <nav>MenuNoise navigation</nav>
        <article><h1>Practical Reading</h1><p>This is the article body with enough useful words to identify the main content.</p>
        <p>It also contains a <a href="https://example.com/reference">reference link</a>.</p></article>
        <footer>FooterNoise</footer></body></html>
    """.trimIndent()

    @Test
    fun kleadExtractsAndConvertsTheArticle() = runBlocking {
        val klead = KleadProcessor().process(html, "https://example.com/article")
        assertTrue(klead.markdown.contains("article body", ignoreCase = true))
        assertFalse(klead.markdown.contains("MenuNoise"))
    }
}
