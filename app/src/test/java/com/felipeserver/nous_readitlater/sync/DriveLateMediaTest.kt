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

    @Test fun rejectsWrongDigestInvalidReferenceAndRevision() {
        assertTrue(runCatching { DriveLateMedia.decode(DriveLateMedia.PREFIX + digest, descriptor.encode()) }.isFailure)
        assertTrue(runCatching { descriptor.copy(reference = "http://example.com/p.png") }.isFailure)
        assertTrue(runCatching { descriptor.copy(bodyRevision = 0L) }.isFailure)
        assertTrue(runCatching { descriptor.copy(mime = "image/svg+xml") }.isFailure)
        assertTrue(runCatching { descriptor.copy(packHash = "invalid") }.isFailure)
        assertTrue(runCatching { descriptor.verifyImage(byteArrayOf(1, 2)) }.isFailure)
    }
}
