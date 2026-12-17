package com.felipeserver.nous_readitlater.sync

import java.util.Base64
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class GoogleIdTokenClaimsTest {
    private val clientId = "1234567890-test.apps.googleusercontent.com"
    private val now = 1_800_000_000L
    private val testNonce = "Y2hhdGdwdC1mb2xpby10ZXN0LW5vbmNlLTIwMjYtMTIzNDU2"

    private fun token(
        issuer: String = "https://accounts.google.com",
        audience: String = clientId,
        subject: String = "google-subject-123",
        email: String = "reader@example.test",
        verified: Any? = true,
        issuedAt: Any = now - 60,
        expiresAt: Any = now + 3600,
        notBefore: Any? = null,
        authorizedParty: Any? = null,
        signature: String = "signature",
        nonce: Any? = testNonce,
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
        nonce?.let { claims.put("nonce", it) }
        fun encode(value: String) = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.toByteArray())
        return "${encode(header.toString())}.${encode(claims.toString())}.$signature"
    }

    @Test fun acceptsConsistentGoogleClaimsAndReturnsOnlySubjectAndEmail() {
        val identity = GoogleIdTokenClaims.parseVerified(token(), "Reader@example.test", clientId, testNonce, now)
        assertEquals("google-subject-123", identity.subject)
        assertEquals("reader@example.test", identity.email)
    }

    @Test fun rejectsMissingOrMismatchedNonce() {
        assertFails(token(nonce = null))
        assertFails(token(nonce = "previous-sign-in-attempt"))
    }

    @Test fun rejectsMalformedExpectedNonce() {
        val failure = runCatching {
            GoogleIdTokenClaims.parseVerified(
                idToken = token(),
                credentialEmail = "reader@example.test",
                expectedAudience = clientId,
                expectedNonce = "too-short",
                nowEpochSeconds = now,
            )
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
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

    @Test fun rejectsWrongJsonTypesForSecuritySensitiveClaims() {
        assertFails(token(verified = "true"))
        assertFails(token(issuedAt = (now - 60).toString()))
        assertFails(token(expiresAt = (now + 3600).toString()))
        assertFails(token(notBefore = (now - 60).toString()))
        assertFails(token(authorizedParty = 123))
    }

    @Test fun rejectsMalformedStructurePayloadAndOversizedToken() {
        assertFails("only.two")
        assertFails("header.@@@@.signature")
        assertFails("header.payload.")
        assertFails("x".repeat(16 * 1024 + 1))
    }

    @Test fun claimsParserAloneDoesNotVerifyJwtSignature() {
        // Production sign-in calls GoogleIdTokenVerifier before this claims-only parser.
        val identity = GoogleIdTokenClaims.parseVerified(
            token(signature = "not-verified"), "reader@example.test", clientId, testNonce, now,
        )
        assertEquals("google-subject-123", identity.subject)
    }

    private fun assertFails(value: String) {
        assertTrue(runCatching {
            GoogleIdTokenClaims.parseVerified(value, "reader@example.test", clientId, testNonce, now)
        }.exceptionOrNull() is IllegalArgumentException)
    }
}
