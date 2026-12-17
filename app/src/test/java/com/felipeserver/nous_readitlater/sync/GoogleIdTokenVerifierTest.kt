package com.felipeserver.nous_readitlater.sync

import java.math.BigInteger
import java.net.Proxy
import java.nio.charset.StandardCharsets
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class GoogleIdTokenVerifierTest {
    @get:Rule val server = MockWebServer()

    private val clientId = "1234567890-test.apps.googleusercontent.com"
    private val now = 1_800_000_000L
    private val testNonce = "Y2hhdGdwdC1mb2xpby10ZXN0LW5vbmNlLTIwMjYtMTIzNDU2"

    private fun provider(clock: () -> Long = { now * 1000L }) = GoogleJwksProvider(
        client = OkHttpClient.Builder().proxy(Proxy.NO_PROXY).build(),
        jwksUrl = server.url("/certs"),
        nowMillis = clock,
    )

    private fun verifier(clock: () -> Long = { now * 1000L }) =
        GoogleIdTokenVerifier(provider(clock))

    private fun rsaKeyPair(bits: Int = 2048): KeyPair =
        KeyPairGenerator.getInstance("RSA").apply { initialize(bits) }.generateKeyPair()

    private fun jwks(vararg entries: Pair<String, KeyPair>): String =
        JSONObject().put("keys", JSONArray().apply {
            entries.forEach { (kid, pair) ->
                val public = pair.public as java.security.interfaces.RSAPublicKey
                put(
                    JSONObject()
                        .put("kty", "RSA")
                        .put("use", "sig")
                        .put("alg", "RS256")
                        .put("kid", kid)
                        .put("n", base64Url(unsignedBytes(public.modulus)))
                        .put("e", base64Url(unsignedBytes(public.publicExponent))),
                )
            }
        }).toString()

    private fun unsignedBytes(value: BigInteger): ByteArray {
        val bytes = value.toByteArray()
        return if (bytes.size > 1 && bytes[0] == 0.toByte()) bytes.copyOfRange(1, bytes.size) else bytes
    }

    private fun token(
        pair: KeyPair,
        kid: String,
        subject: String = "google-subject-123",
        algorithm: String = "RS256",
        type: String = "JWT",
        b64: Boolean? = null,
        critical: Boolean = false,
        signer: KeyPair = pair,
        nonce: String? = testNonce,
    ): String {
        val header = JSONObject().put("alg", algorithm).put("kid", kid).put("typ", type)
        b64?.let { header.put("b64", it) }
        if (critical) header.put("crit", JSONArray().put("b64"))
        val claims = JSONObject()
            .put("iss", "https://accounts.google.com")
            .put("aud", clientId)
            .put("sub", subject)
            .put("email", "reader@example.test")
            .put("email_verified", true)
            .put("iat", now - 60)
            .put("exp", now + 3600)
        nonce?.let { claims.put("nonce", it) }
        val signingInput = base64Url(header.toString().toByteArray()) + "." +
            base64Url(claims.toString().toByteArray())
        val signature = Signature.getInstance("SHA256withRSA").run {
            initSign(signer.private)
            update(signingInput.toByteArray(StandardCharsets.US_ASCII))
            sign()
        }
        return signingInput + "." + base64Url(signature)
    }

    private fun base64Url(value: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value)

    private suspend fun GoogleIdTokenVerifier.verifyTestToken(
        idToken: String,
        credentialEmail: String,
        expectedAudience: String,
        nowEpochSeconds: Long = now,
        expectedNonce: String = testNonce,
    ) = verify(idToken, credentialEmail, expectedAudience, expectedNonce, nowEpochSeconds)

    private fun enqueueKeys(
        body: String,
        cacheControl: String = "public, max-age=3600",
        age: String? = null,
    ) {
        val response = MockResponse()
            .addHeader("Content-Type", "application/json; charset=UTF-8")
            .addHeader("Cache-Control", cacheControl)
        age?.let { response.addHeader("Age", it) }
        server.enqueue(response.setBody(body))
    }

    @Test fun verifiesRs256AndCachesTheKeySet() = runBlocking {
        val pair = rsaKeyPair()
        enqueueKeys(jwks("key-1" to pair))
        val verifier = verifier()

        val first = verifier.verifyTestToken(token(pair, "key-1"), "reader@example.test", clientId, now)
        val second = verifier.verifyTestToken(
            token(pair, "key-1", subject = "google-subject-456"),
            "reader@example.test",
            clientId,
            now,
        )

        assertEquals("google-subject-123", first.subject)
        assertEquals("google-subject-456", second.subject)
        assertEquals(1, server.requestCount)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/certs", request.path)
        assertEquals("application/json", request.getHeader("Accept"))
        assertNull(request.getHeader("Authorization"))
        assertNull(request.getHeader("Cookie"))
        assertNull(request.getHeader("Referer"))
    }

    @Test fun rejectsMissingOrUnsupportedTypeCriticalAndUnencodedHeaders() = runBlocking {
        val pair = rsaKeyPair()
        val verifier = verifier()
        val invalidTokens = listOf(
            token(pair, "key-1", type = ""),
            token(pair, "key-1", type = "JWE"),
            token(pair, "key-1", b64 = false),
            token(pair, "key-1", critical = true),
        )

        invalidTokens.forEach { value ->
            assertTrue(runCatching {
                verifier.verifyTestToken(value, "reader@example.test", clientId, now)
            }.isFailure)
        }
        assertEquals(0, server.requestCount)
    }

    @Test fun refreshesExpiredKeySetAfterAdvertisedMaxAge() = runBlocking {
        val pair = rsaKeyPair()
        var clock = now * 1000L
        enqueueKeys(jwks("key-1" to pair), "public, max-age=1")
        enqueueKeys(jwks("key-1" to pair), "public, max-age=3600")
        val verifier = verifier { clock }

        verifier.verifyTestToken(token(pair, "key-1"), "reader@example.test", clientId, now)
        clock += 1_001L
        verifier.verifyTestToken(token(pair, "key-1"), "reader@example.test", clientId, now)
        assertEquals(2, server.requestCount)
    }

    @Test fun ageHeaderReducesTheRemainingKeySetCacheLifetime() = runBlocking {
        val pair = rsaKeyPair()
        var clock = now * 1000L
        enqueueKeys(jwks("key-1" to pair), "public, max-age=60", age = "59")
        enqueueKeys(jwks("key-1" to pair), "public, max-age=60")
        val verifier = verifier { clock }

        verifier.verifyTestToken(token(pair, "key-1"), "reader@example.test", clientId, now)
        clock += 1_001L
        verifier.verifyTestToken(token(pair, "key-1"), "reader@example.test", clientId, now)

        assertEquals(2, server.requestCount)
    }

    @Test fun noCacheFieldNameForcesJwksRevalidation() = runBlocking {
        val pair = rsaKeyPair()
        enqueueKeys(jwks("key-1" to pair), "public, no-cache = \"set-cookie\"")
        enqueueKeys(jwks("key-1" to pair), "public, no-cache = \"set-cookie\"")
        val verifier = verifier()

        repeat(2) {
            verifier.verifyTestToken(token(pair, "key-1"), "reader@example.test", clientId, now)
        }
        assertEquals(2, server.requestCount)
    }

    @Test fun malformedMaxAgeDisablesJwksCaching() = runBlocking {
        val pair = rsaKeyPair()
        enqueueKeys(jwks("key-1" to pair), "public, max-age=invalid")
        enqueueKeys(jwks("key-1" to pair), "public, max-age=invalid")
        val verifier = verifier()

        repeat(2) {
            verifier.verifyTestToken(token(pair, "key-1"), "reader@example.test", clientId, now)
        }
        assertEquals(2, server.requestCount)
    }

    @Test fun malformedAgeDisablesJwksCaching() = runBlocking {
        val pair = rsaKeyPair()
        enqueueKeys(jwks("key-1" to pair), "public, max-age=3600", age = "invalid")
        enqueueKeys(jwks("key-1" to pair), "public, max-age=3600")
        val verifier = verifier()

        repeat(2) {
            verifier.verifyTestToken(token(pair, "key-1"), "reader@example.test", clientId, now)
        }
        assertEquals(2, server.requestCount)
    }

    @Test fun rejectsMissingOrMismatchedSignInNonceAfterSignatureVerification() = runBlocking {
        val pair = rsaKeyPair()
        enqueueKeys(jwks("key-1" to pair))
        val verifier = verifier()

        val mismatch = runCatching {
            verifier.verifyTestToken(
                token(pair, "key-1", nonce = "previous-sign-in-attempt"),
                "reader@example.test", clientId, now,
            )
        }.exceptionOrNull()
        assertTrue(mismatch is GoogleIdTokenVerificationException)

        val missing = runCatching {
            verifier.verifyTestToken(
                token(pair, "key-1", nonce = null),
                "reader@example.test", clientId, now,
            )
        }.exceptionOrNull()
        assertTrue(missing is GoogleIdTokenVerificationException)
        assertEquals(1, server.requestCount)
    }

    @Test fun rejectsWeakRsaModulusFromTheKeySet() = runBlocking {
        val weak = rsaKeyPair(1024)
        enqueueKeys(jwks("weak-key" to weak))
        val verifier = verifier()

        assertTrue(runCatching {
            verifier.verifyTestToken(token(weak, "weak-key"), "reader@example.test", clientId, now)
        }.isFailure)
        assertEquals(1, server.requestCount)
    }

    @Test fun rejectsForgedSignatureAndUnsupportedAlgorithmBeforeFetchingKeys() = runBlocking {
        val trusted = rsaKeyPair()
        val attacker = rsaKeyPair()
        enqueueKeys(jwks("key-1" to trusted))
        val verifier = verifier()

        assertTrue(runCatching {
            verifier.verifyTestToken(
                token(trusted, "key-1", signer = attacker),
                "reader@example.test",
                clientId,
                now,
            )
        }.isFailure)
        assertEquals(1, server.requestCount)

        assertTrue(runCatching {
            verifier.verifyTestToken(
                token(trusted, "key-1", algorithm = "none"),
                "reader@example.test",
                clientId,
                now,
            )
        }.isFailure)
        assertEquals(1, server.requestCount)
    }

    @Test fun refreshesTheKeySetWhenGoogleRotatesTheKid() = runBlocking {
        val oldKey = rsaKeyPair()
        val newKey = rsaKeyPair()
        enqueueKeys(jwks("old-kid" to oldKey))
        enqueueKeys(jwks("new-kid" to newKey))
        val verifier = verifier()

        assertEquals(
            "google-subject-123",
            verifier.verifyTestToken(token(oldKey, "old-kid"), "reader@example.test", clientId, now).subject,
        )
        assertEquals(
            "google-subject-123",
            verifier.verifyTestToken(token(newKey, "new-kid"), "reader@example.test", clientId, now).subject,
        )
        assertEquals(2, server.requestCount)
    }

    @Test fun unknownKidRefreshesOnceThenFailsClosedWithoutRepeatedFetches() = runBlocking {
        val published = rsaKeyPair()
        val unknown = rsaKeyPair()
        enqueueKeys(jwks("published" to published))
        enqueueKeys(jwks("published" to published))
        val verifier = verifier()

        verifier.verifyTestToken(token(published, "published"), "reader@example.test", clientId, now)
        repeat(2) {
            assertTrue(runCatching {
                verifier.verifyTestToken(token(unknown, "not-published"), "reader@example.test", clientId, now)
            }.isFailure)
        }
        assertEquals(2, server.requestCount)
    }

    @Test fun noStoreKeySetIsFetchedAgainForTheNextVerification() = runBlocking {
        val pair = rsaKeyPair()
        enqueueKeys(jwks("key-1" to pair), "no-store")
        enqueueKeys(jwks("key-1" to pair), "no-store")
        val verifier = verifier()

        repeat(2) {
            verifier.verifyTestToken(token(pair, "key-1"), "reader@example.test", clientId, now)
        }
        assertEquals(2, server.requestCount)
    }

    @Test fun rejectsRedirectsServerErrorsAndOversizedKeySets() = runBlocking {
        val pair = rsaKeyPair()
        val verifier = verifier()
        val idToken = token(pair, "key-1")

        server.enqueue(MockResponse().setResponseCode(302).addHeader("Location", "/redirected"))
        assertTrue(runCatching {
            verifier.verifyTestToken(idToken, "reader@example.test", clientId, now)
        }.isFailure)
        assertEquals(1, server.requestCount)

        server.enqueue(MockResponse().setResponseCode(503).setBody("unavailable"))
        assertTrue(runCatching {
            verifier.verifyTestToken(idToken, "reader@example.test", clientId, now)
        }.isFailure)
        assertEquals(2, server.requestCount)

        server.enqueue(
            MockResponse()
                .addHeader("Content-Type", "application/json")
                .setBody(" ".repeat(64 * 1024 + 1)),
        )
        assertTrue(runCatching {
            verifier.verifyTestToken(idToken, "reader@example.test", clientId, now)
        }.isFailure)
        assertEquals(3, server.requestCount)
    }

    @Test fun rejectsMoreThanTheBoundedNumberOfJwksEntries() = runBlocking {
        val pair = rsaKeyPair()
        val entries = Array(17) { index -> "key-$index" to pair }
        enqueueKeys(jwks(*entries))
        val verifier = verifier()

        assertTrue(runCatching {
            verifier.verifyTestToken(token(pair, "key-0"), "reader@example.test", clientId, now)
        }.isFailure)
        assertEquals(1, server.requestCount)
    }

    @Test fun rejectsNonGoogleJwksEndpointsAtConstruction() {
        val invalidUrls = listOf(
            "http://example.com/certs".toHttpUrl(),
            "https://example.com/certs".toHttpUrl(),
            "https://www.googleapis.com.evil.test/oauth2/v3/certs".toHttpUrl(),
            "https://www.googleapis.com/oauth2/v3/certs?redirect=https://attacker.test".toHttpUrl(),
        )
        invalidUrls.forEach { url ->
            val failure = runCatching {
                GoogleJwksProvider(client = OkHttpClient(), jwksUrl = url)
            }.exceptionOrNull()
            assertTrue(failure is IllegalArgumentException)
        }
    }

    @Test fun cancelsTheInFlightJwksRequest() = runBlocking {
        val pair = rsaKeyPair()
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val verifier = verifier()
        val job = launch(Dispatchers.IO) {
            verifier.verifyTestToken(token(pair, "key-1"), "reader@example.test", clientId, now)
        }

        assertNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        job.cancelAndJoin()
        assertTrue(job.isCancelled)
    }
}
