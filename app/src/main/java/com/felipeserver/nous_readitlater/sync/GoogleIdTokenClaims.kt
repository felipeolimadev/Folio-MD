package com.felipeserver.nous_readitlater.sync

import java.util.Base64
import org.json.JSONObject

/**
 * Checks Google ID token claim consistency after [GoogleIdTokenVerifier] verifies RS256.
 *
 * This parser is not an independent signature boundary; callers must use the verifier first.
 * The app does not persist the ID token.
 */
internal object GoogleIdTokenClaims {
    private const val MAX_TOKEN_LENGTH = 16 * 1024
    private const val CLOCK_SKEW_SECONDS = 60L
    private val acceptedIssuers = setOf("https://accounts.google.com", "accounts.google.com")
    private val NONCE_PATTERN = Regex("""^[A-Za-z0-9_-]{32,128}$""")

    fun parseVerified(
        idToken: String,
        credentialEmail: String,
        expectedAudience: String,
        expectedNonce: String,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
    ): GoogleIdentityProfile {
        require(idToken.length in 1..MAX_TOKEN_LENGTH) { "Google ID token size is invalid" }
        require(GoogleAuthDiagnostics.isWebClientId(expectedAudience)) { "Google OAuth audience is invalid" }
        require(credentialEmail.isNotBlank()) { "Google credential email is missing" }

        val parts = idToken.split('.', limit = 4)
        require(parts.size == 3 && parts[0].isNotBlank() && parts[1].isNotBlank() && parts[2].isNotBlank()) {
            "Google ID token structure is invalid"
        }

        val claims = try {
            val payload = Base64.getUrlDecoder().decode(parts[1])
            JSONObject(String(payload, Charsets.UTF_8))
        } catch (failure: Exception) {
            throw IllegalArgumentException("Google ID token claims are malformed", failure)
        }
        require(NONCE_PATTERN.matches(expectedNonce)) { "Google sign-in nonce is invalid" }
        require(claims.opt("nonce") == expectedNonce) {
            "Google ID token nonce does not match this sign-in attempt"
        }

        val issuer = claims.opt("iss") as? String
        require(issuer in acceptedIssuers) { "Google ID token issuer is invalid" }
        val audience = claims.opt("aud") as? String
        require(audience == expectedAudience) { "Google ID token audience does not match this app" }

        val authorizedParty = if (claims.has("azp") && !claims.isNull("azp")) {
            claims.opt("azp") as? String
                ?: throw IllegalArgumentException("Google ID token authorized party is invalid")
        } else null
        require(authorizedParty == null || authorizedParty == expectedAudience) {
            "Google ID token authorized party does not match this app"
        }

        val issuedAt = integerClaim(claims, "iat") ?: 0L
        val expiresAt = integerClaim(claims, "exp") ?: 0L
        val notBefore = if (claims.has("nbf") && !claims.isNull("nbf")) {
            integerClaim(claims, "nbf") ?: Long.MAX_VALUE
        } else 0L
        require(issuedAt > 0L && issuedAt <= nowEpochSeconds + CLOCK_SKEW_SECONDS) {
            "Google ID token issue time is invalid"
        }
        require(expiresAt > nowEpochSeconds && expiresAt > issuedAt) {
            "Google ID token has expired or has an invalid lifetime"
        }
        require(notBefore == 0L || notBefore <= nowEpochSeconds + CLOCK_SKEW_SECONDS) {
            "Google ID token is not active yet"
        }

        val email = (claims.opt("email") as? String).orEmpty().trim()
        require(email.isNotBlank() && email.equals(credentialEmail.trim(), ignoreCase = true)) {
            "Google ID token email does not match the credential"
        }
        require(claims.opt("email_verified") == true) { "Google email is not verified" }

        val subject = (claims.opt("sub") as? String).orEmpty()
        require(subject.isNotBlank() && subject.length <= 255 &&
            subject.none { it.isWhitespace() || it.isISOControl() }) {
            "Google ID token subject is invalid"
        }
        return GoogleIdentityProfile(subject, email)
    }

    private fun integerClaim(claims: JSONObject, name: String): Long? {
        val value = claims.opt(name) as? Number ?: return null
        val numeric = value.toDouble()
        if (!numeric.isFinite()) return null
        val result = value.toLong()
        return result.takeIf { numeric == result.toDouble() }
    }
}
