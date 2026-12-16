package com.felipeserver.nous_readitlater.processing

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class KleadStructuredContentTest {
    @Test fun pinnedExtractorPreservesTableCellsAndCodeInReadableArticle() = runBlocking {
        val prose = "This technical guide explains the relationship between recorded measurements and the resulting calculation. Each observation is retained in the table for comparison with the example implementation."
        val html = """
            <html><head><title>Measurement guide</title></head><body>
            <article><h1>Measurement guide</h1>
            <p>$prose</p>
            <table><thead><tr><th>Measurement</th><th>Result</th></tr></thead>
            <tbody><tr><td>Temperature</td><td>42</td></tr>
            <tr><td>Pressure</td><td>73</td></tr></tbody></table>
            <p>$prose</p>
            <pre><code class="language-kotlin">fun measure() {
                val total = 42 + 73
                println(total)
            }</code></pre>
            <p>$prose</p></article></body></html>
        """.trimIndent()
        val result = KleadProcessor().process(html, "https://example.com/guide").markdown
        assertTrue(result.contains("| Measurement | Result |"))
        assertTrue(result.contains("| Temperature | 42 |"))
        assertTrue(result.contains("| Pressure | 73 |"))
        assertTrue(result.contains("val total = 42 + 73"))
        assertTrue(result.contains("println(total)"))
        assertTrue(result.contains("fun measure() {"))
        assertTrue(Regex("(?m)^ {0,3}(`{3,}|~{3,})").containsMatchIn(result))
    }
}
