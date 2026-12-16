package com.felipeserver.nous_readitlater.data

import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import org.junit.Assert.*
import org.junit.Test

class HtmlCaptureDecodingTest {
    private val western = Charset.forName("windows-1252")

    @Test fun byteOrderMarkOverridesConflictingTransportAndMeta() {
        val html = "<meta charset=windows-1252><p>ação €</p>"
        val utf8 = byteArrayOf(0xef.toByte(), 0xbb.toByte(), 0xbf.toByte()) + html.toByteArray()
        assertEquals(html, HtmlCaptureDecoding.decode(utf8, "text/html; charset=windows-1252"))
        val utf16 = byteArrayOf(0xff.toByte(), 0xfe.toByte()) + html.toByteArray(Charsets.UTF_16LE)
        assertEquals(html, HtmlCaptureDecoding.decode(utf16, "text/html; charset=utf-8"))
    }

    @Test fun transportCharsetOverridesMetaAndMapsHtmlWesternAliases() {
        val html = "<meta charset=utf-8><p>“edição” €</p>"
        assertEquals(html, HtmlCaptureDecoding.decode(html.toByteArray(western), "text/html; Charset = \"ISO-8859-1\""))
    }

    @Test fun readsEarlyMetaAndHttpEquivWithDifferentAttributeOrders() {
        val html = "<meta charset='windows-1252'><p>Ã©</p>"
        assertEquals(html, HtmlCaptureDecoding.decode(html.toByteArray(western), "text/html"))
        val legacy = "<meta content='text/html; charset=windows-1252' http-equiv='Content-Type'><p>Ã©</p>"
        assertEquals(legacy, HtmlCaptureDecoding.decode(legacy.toByteArray(western), "text/html"))
    }

    @Test fun ignoresCommentAndScriptDeclarationsAndStopsAtBody() {
        val html = "<!-- <meta charset=windows-1252> --><script>var a='<meta charset=windows-1252>';</script><body><meta charset=windows-1252><p>ação</p>"
        assertEquals(html, HtmlCaptureDecoding.decode(html.toByteArray(), "text/html"))
        val late = " ".repeat(1024) + "<meta charset=windows-1252><p>ação</p>"
        assertEquals(late, HtmlCaptureDecoding.decode(late.toByteArray(), "text/html"))
    }

    @Test fun undeclaredEncodingUsesUtf8ThenWesternButDeclaredInvalidUtf8Fails() {
        val html = "<p>ação €</p>"
        assertEquals(html, HtmlCaptureDecoding.decode(html.toByteArray(), "text/html"))
        assertEquals(html, HtmlCaptureDecoding.decode(html.toByteArray(western), "text/html"))
        assertTrue(runCatching {
            HtmlCaptureDecoding.decode(html.toByteArray(western), "text/html; charset=utf-8")
        }.exceptionOrNull() is CharacterCodingException)
        assertTrue(runCatching { HtmlCaptureDecoding.decode(byteArrayOf(0), "") }.isFailure)
    }

    @Test fun rejectsIncompleteResponseAndOnlyFollowsNavigableRedirects() {
        for (status in listOf(204, 205, 206, 304, 401, 403)) {
            val error = runCatching { HtmlCaptureDecoding.requireCompleteResponse(status, null, null) }.exceptionOrNull()
            assertTrue(error is CaptureHttpException)
            assertNull(CaptureRetryPolicy.delayMillis(error as CaptureHttpException, 1))
        }
        assertTrue(runCatching { HtmlCaptureDecoding.requireCompleteResponse(200, "bytes 0-10/50", null) }.isFailure)
        HtmlCaptureDecoding.requireCompleteResponse(200, null, null)
        for (status in listOf(301, 302, 303, 307, 308)) assertTrue(HtmlCaptureDecoding.isRedirect(status))
        for (status in listOf(300, 304, 305, 306)) assertFalse(HtmlCaptureDecoding.isRedirect(status))
    }
}
