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

    @Test fun streamedPublicArticleIsReconstructedWithoutExecutingJavascript() = runBlocking {
        val first = "The public research report explains the original observations and how the authors collected the measurements under controlled conditions."
        val second = "The results are presented for comparison and discussion. Readers can examine the original data and interpret the findings independently."
        val html = """
            <html><head><title>Public research report</title></head><body>
            <article><h1>Public research report</h1>
            <!--$?--><template id="B:0"></template><p>Loading...</p><!--/$-->
            </article>
            <div hidden id="S:0"><p>$first</p><p>$second</p></div>
            <script>${'$'}RC("B:0","S:0")</script>
            </body></html>
        """.trimIndent()
        val result = KleadProcessor().process(html, "https://example.com/public-report")
        assertTrue(result.markdown.contains(first))
        assertTrue(result.markdown.contains(second))
        assertFalse(result.markdown.contains("Loading..."))
        assertFalse(result.markdown.contains("RC("))
    }

    @Test fun browserAndAccessFailuresAreDistinct() {
        fun reason(markdown: String) = (runCatching {
            CaptureContentPolicy.requireReadable(markdown, "Example")
        }.exceptionOrNull() as CaptureRejectedException).reason
        assertEquals(CaptureRejection.BrowserRequired, reason("Loading..."))
        assertEquals(CaptureRejection.AccessRequired, reason("Access denied"))
        assertEquals(CaptureRejection.EmptyBody, reason("# Example"))
    }

}
