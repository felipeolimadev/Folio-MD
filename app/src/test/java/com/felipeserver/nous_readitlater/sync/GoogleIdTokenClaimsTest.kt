package com.felipeserver.nous_readitlater.sync

import android.util.Base64
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class GoogleIdTokenClaimsTest {
    private val clientId = "1234567890-test.apps.googleusercontent.com"
    private val now = 1_800_000_000L

    private fun token(
        issuer: String = "https://accounts.google.com",
        audience: String = clientId,
        subject: String = "google-subject-123",
        email: String = "reader@example.test",
        verified: Boolean = true,
        issuedAt: Long = now - 60,
        expiresAt: Long = now + 3600,
        notBefore: Long? = null,
        authorizedParty: String? = null,
        signature: String = "signature",
    ): String {
        val header = JSONObject().put("alg", "RS256").put("typ", "JWT")
        val claims = JSONObject()
            .put("iss", issuer)
            .put("aud", audience)
            .put("sub", subject)
            .put("email", email)
            .put("email_verified", verified)
            .put("iat", issuedAt)
            .put("exp", expiresAt)
        notBefore?.let { claims.put("nbf", it) }
        authorizedParty?.let { claims.put("azp", it) }
        fun encode(value: String) = Base64.encodeToString(
            value.toByteArray(), Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP,
        )
        return "${encode(header.toString())}.${encode(claims.toString())}.$signature"
    }

    @Test fun acceptsConsistentGoogleClaimsAndReturnsOnlySubjectAndEmail() {
        val identity = GoogleIdTokenClaims.parse(token(), "Reader@example.test", clientId, now)
        assertEquals("google-subject-123", identity.subject)
        assertEquals("reader@example.test", identity.email)
    }

    @Test fun rejectsWrongIssuerAudienceAndAuthorizedParty() {
        assertFails(token(issuer = "https://attacker.example"))
        assertFails(token(audience = "another-client.apps.googleusercontent.com"))
        assertFails(token(authorizedParty = "another-client.apps.googleusercontent.com"))
    }

    @Test fun rejectsExpiredFutureAndNotYetValidTokens() {
        assertFails(token(expiresAt = now))
        assertFails(token(issuedAt = now + 61))
        assertFails(token(notBefore = now + 61))
    }

    @Test fun rejectsUnverifiedOrMismatchedEmailAndInvalidSubject() {
        assertFails(token(verified = false))
        assertFails(token(email = "different@example.test"))
        assertFails(token(subject = "subject with spaces"))
        assertFails(token(subject = ""))
    }

    @Test fun rejectsMalformedStructurePayloadAndOversizedToken() {
        assertFails("only.two")
        assertFails("header.@@@@.signature")
        assertFails("header.payload.")
        assertFails("x".repeat(16 * 1024 + 1))
    }

    @Test fun doesNotClaimToVerifyJwtSignature() {
        // Parsing validates claims only; the opaque signature is intentionally not verified here.
        val identity = GoogleIdTokenClaims.parse(token(signature = "not-verified"), "reader@example.test", clientId, now)
        assertEquals("google-subject-123", identity.subject)
    }

    private fun assertFails(value: String) {
        assertTrue(runCatching {
            GoogleIdTokenClaims.parse(value, "reader@example.test", clientId, now)
        }.exceptionOrNull() is IllegalArgumentException)
    }
}
