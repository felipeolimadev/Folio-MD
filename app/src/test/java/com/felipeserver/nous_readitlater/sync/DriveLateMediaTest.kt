package com.felipeserver.nous_readitlater.sync

import org.junit.Assert.*
import org.junit.Test

class DriveLateMediaTest {
    private val digest = "a".repeat(64)
    private val descriptor = DriveLateMedia("article", 2L, "body-op", "https://example.com/p.png",
        "image/png", digest, "pack-id", digest)

    @Test fun independentDescriptorRoundTripsWithoutBodyPayload() {
        val bytes = descriptor.encode()
        val name = DriveLateMedia.PREFIX + DriveV2Codec.hash(bytes)
        assertEquals(descriptor, DriveLateMedia.decode(name, bytes))
        assertFalse(DriveV2Codec.decode(bytes).has("primaryMarkdown"))
    }

    @Test fun relativeMarkdownReferencesRoundTripWithoutChangingTheirRawKey() {
        val relative = descriptor.copy(reference = "../images/p.png")
        val protocolRelative = descriptor.copy(reference = "//cdn.example.com/p.png")
        for (candidate in listOf(relative, protocolRelative)) {
            val bytes = candidate.encode()
            val name = DriveLateMedia.PREFIX + DriveV2Codec.hash(bytes)
            assertEquals(candidate, DriveLateMedia.decode(name, bytes))
        }
    }

    @Test fun rejectsWrongDigestInvalidReferenceAndRevision() {
        assertTrue(runCatching { DriveLateMedia.decode(DriveLateMedia.PREFIX + digest, descriptor.encode()) }.isFailure)
        assertTrue(runCatching { descriptor.copy(reference = "http://example.com/p.png") }.isFailure)
        assertTrue(runCatching { descriptor.copy(reference = "data:image/png;base64,AAAA") }.isFailure)
        assertTrue(runCatching { descriptor.copy(reference = "javascript:alert(1)") }.isFailure)
        assertTrue(runCatching { descriptor.copy(reference = "file:///data/image.png") }.isFailure)
        assertTrue(runCatching { descriptor.copy(bodyRevision = 0L) }.isFailure)
        assertTrue(runCatching { descriptor.copy(mime = "image/svg+xml") }.isFailure)
        assertTrue(runCatching { descriptor.copy(packHash = "invalid") }.isFailure)
        assertTrue(runCatching { descriptor.verifyImage(byteArrayOf(1, 2)) }.isFailure)
    }
}
