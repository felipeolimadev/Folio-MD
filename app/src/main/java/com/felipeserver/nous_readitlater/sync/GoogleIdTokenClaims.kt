package com.felipeserver.nous_readitlater.sync

import android.util.Base64
import org.json.JSONObject

/**
 * Checks claim consistency before a Google subject is used as a local account key.
 *
 * This is deliberately not JWT signature verification and must not be treated as
 * server-side authentication. The app does not persist the ID token.
 */
internal object GoogleIdTokenClaims {
    private const val MAX_TOKEN_LENGTH = 16 * 1024
    private const val CLOCK_SKEW_SECONDS = 60L
    private val acceptedIssuers = setOf("https://accounts.google.com", "accounts.google.com")

    fun parse(
        idToken: String,
        credentialEmail: String,
        expectedAudience: String,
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
            val payload = Base64.decode(
                parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP,
            )
            JSONObject(String(payload, Charsets.UTF_8))
        } catch (failure: Exception) {
            throw IllegalArgumentException("Google ID token claims are malformed", failure)
        }

        val issuer = claims.optString("iss")
        require(issuer in acceptedIssuers) { "Google ID token issuer is invalid" }
        require(claims.optString("aud") == expectedAudience) { "Google ID token audience does not match this app" }

        val authorizedParty = if (claims.has("azp") && !claims.isNull("azp")) claims.optString("azp") else null
        require(authorizedParty == null || authorizedParty == expectedAudience) {
            "Google ID token authorized party does not match this app"
        }

        val issuedAt = claims.optLong("iat", 0L)
        val expiresAt = claims.optLong("exp", 0L)
        val notBefore = claims.optLong("nbf", 0L)
        require(issuedAt > 0L && issuedAt <= nowEpochSeconds + CLOCK_SKEW_SECONDS) {
            "Google ID token issue time is invalid"
        }
        require(expiresAt > nowEpochSeconds && expiresAt > issuedAt) {
            "Google ID token has expired or has an invalid lifetime"
        }
        require(notBefore == 0L || notBefore <= nowEpochSeconds + CLOCK_SKEW_SECONDS) {
            "Google ID token is not active yet"
        }

        val email = claims.optString("email").trim()
        require(email.isNotBlank() && email.equals(credentialEmail.trim(), ignoreCase = true)) {
            "Google ID token email does not match the credential"
        }
        require(claims.optBoolean("email_verified", false)) { "Google email is not verified" }

        val subject = claims.optString("sub")
        require(subject.isNotBlank() && subject.length <= 255 &&
            subject.none { it.isWhitespace() || it.isISOControl() }) {
            "Google ID token subject is invalid"
        }
        return GoogleIdentityProfile(subject, email)
    }
}
