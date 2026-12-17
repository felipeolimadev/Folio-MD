package com.felipeserver.nous_readitlater.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderAnnotationSyncTest {
    @Test
    fun highlightColorRoundTripsWithAnnotationWireValue() {
        val annotation = ReaderAnnotationEntity(
            articleId = "article-1",
            id = "highlight-1",
            quote = "A selected passage",
            note = "A margin comment",
            block = 3,
            createdAt = 123L,
            highlightColor = "blue",
        )

        val decoded = decodeAnnotation(
            "article-1", ANNOTATION_PREFIX + "highlight-1", annotation.syncValue(),
        )

        assertEquals(annotation, decoded)
    }

    @Test
    fun legacyWireValueDefaultsToAmberWithoutLosingTheAnnotation() {
        val legacy = JSONObject()
            .put("quote", "Legacy quote")
            .put("note", "Legacy comment")
            .put("block", 2)
            .put("createdAt", 456L)
            .toString()

        val decoded = decodeAnnotation("article-1", "annotation.legacy-1", legacy)

        assertNotNull(decoded)
        assertEquals("Legacy quote", decoded!!.quote)
        assertEquals("Legacy comment", decoded.note)
        assertEquals(ReaderHighlightColor.DEFAULT, decoded.highlightColor)
    }

    @Test
    fun unknownFutureColorIdsSurviveOlderClientsButMalformedIdsFallBackSafely() {
        fun payload(color: String) = JSONObject()
            .put("quote", "Quote")
            .put("note", "")
            .put("block", JSONObject.NULL)
            .put("createdAt", 1L)
            .put("highlightColor", color)
            .toString()

        val future = decodeAnnotation("article-1", "annotation.future", payload("copper"))
        val malformed = decodeAnnotation("article-1", "annotation.malformed", payload("not a color"))

        assertEquals("copper", future?.highlightColor)
        assertEquals(ReaderHighlightColor.DEFAULT, malformed?.highlightColor)
        assertTrue(ReaderHighlightColor.isSupported("amber"))
        assertNull(decodeAnnotation("article-1", "annotation.bad/id", payload("blue")))
    }
}
