package com.felipeserver.nous_readitlater.processing

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class KleadRecoveryTest {
    @Test fun malformedParagraphsAndUnclosedTableCellsAreRecoveredByPinnedExtractor() = runBlocking {
        val first = "The first observation explains how a measurement is obtained from a calibrated instrument and recorded for later comparison."
        val second = "The second observation describes the result of the experiment and the importance of keeping the original measurements."
        val html = """
            <!doctype html><html><head><title>Field observations</title></head><body>
            <article><h1>Field observations</h1><p>$first
            <p>$second
            <table><tr><th>Sample<th>Value<tr><td>North<td>42</table>
            <p>The recorded values remain available for future analysis without changing the original observations.
        """.trimIndent()
        val result = KleadProcessor().process(html, "https://example.com/observations")
        assertTrue(result.markdown.contains(first))
        assertTrue(result.markdown.contains(second))
        assertTrue(result.markdown.contains("| North | 42 |"))
    }

    @Test fun emptyScriptShellDoesNotBecomeSavedArticle() = runBlocking {
        val html = """
            <html><head><title>Loading</title></head><body>
            <div id="root"></div><script>window.startApp = true;</script>
            </body></html>
        """.trimIndent()
        assertTrue(runCatching {
            KleadProcessor().process(html, "https://example.com/app")
        }.isFailure)
    }

    @Test fun exactLoadingOrAccessMessagesAndTitleOnlyAreRejected() {
        for (value in listOf("Loading...", "Carregando…", "# Access denied",
            "# Example\n\nPlease enable JavaScript to continue", "# Example")) {
            assertTrue(value, runCatching {
                CaptureContentPolicy.requireReadable(value, "Example")
            }.isFailure)
        }
    }

    @Test fun briefArticlesCodeAndLegitimateDiscussionRemainUntouched() {
        for (value in listOf("42", "A short observation.", "# Example\n\nA brief finding.",
            "# Loading\n\nLoading is a key stage in this process.",
            "`Loading`", "| Key | Value |\n| --- | --- |\n| A | 1 |",
            "![Diagram](https://example.com/a.png)")) {
            CaptureContentPolicy.requireReadable(value, "Example")
        }
    }
}
