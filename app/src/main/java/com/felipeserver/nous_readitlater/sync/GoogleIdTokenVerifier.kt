package com.felipeserver.nous_readitlater.sync

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.math.BigInteger
import java.net.Proxy
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.interfaces.RSAPublicKey
import java.security.spec.RSAPublicKeySpec
import java.util.Base64
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.Call
import okhttp3.Callback
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal class GoogleIdTokenVerificationException(cause: Throwable) :
    IllegalStateException("Google ID token verification failed", cause)

internal fun interface GooglePublicKeyProvider {
    suspend fun keyFor(kid: String): PublicKey
}

/** Verifies the JWS signature before a Google subject can become a local account key. */
internal class GoogleIdTokenVerifier(
    private val keyProvider: GooglePublicKeyProvider,
) {
    suspend fun verify(
        idToken: String,
        credentialEmail: String,
        expectedAudience: String,
        expectedNonce: String,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
    ): GoogleIdentityProfile = try {
        require(idToken.length in 1..MAX_TOKEN_LENGTH) { "Google ID token size is invalid" }
        val parts = idToken.split('.', limit = 4)
        require(parts.size == 3 && parts.all { it.isNotBlank() }) {
            "Google ID token structure is invalid"
        }
        require(parts[2].length <= MAX_SIGNATURE_ENCODED_CHARS) {
            "Google ID token signature size is invalid"
        }

        val headerBytes = try {
            Base64.getUrlDecoder().decode(parts[0])
        } catch (failure: Exception) {
            throw IllegalArgumentException("Google ID token header is malformed", failure)
        }
        require(headerBytes.size in 2..MAX_HEADER_BYTES) { "Google ID token header size is invalid" }
        val header = try {
            JSONObject(String(headerBytes, StandardCharsets.UTF_8))
        } catch (failure: Exception) {
            throw IllegalArgumentException("Google ID token header is malformed", failure)
        }

        require(header.opt("alg") == "RS256") { "Google ID token algorithm is not supported" }
        require(header.opt("typ") == "JWT") { "Google ID token type is invalid" }
        require(
            !header.has("jku") && !header.has("x5u") && !header.has("jwk") &&
                !header.has("x5c") && !header.has("crit") &&
                (!header.has("b64") || header.opt("b64") == true),
        ) {
            "Google ID token contains unsupported key indirection or critical extensions"
        }
        val kid = header.opt("kid") as? String ?: ""
        require(KID_PATTERN.matches(kid)) { "Google ID token key ID is invalid" }

        val publicKey = keyProvider.keyFor(kid) as? RSAPublicKey
            ?: throw IllegalArgumentException("Google signing key is not RSA")
        require(
            publicKey.modulus.bitLength() in MIN_RSA_BITS..MAX_RSA_BITS &&
                publicKey.modulus.testBit(0) &&
                publicKey.publicExponent > BigInteger.ONE &&
                publicKey.publicExponent.bitLength() <= 32 &&
                publicKey.publicExponent.testBit(0) &&
                publicKey.publicExponent < publicKey.modulus,
        ) { "Google signing key parameters are invalid" }

        val signatureBytes = try {
            Base64.getUrlDecoder().decode(parts[2])
        } catch (failure: Exception) {
            throw IllegalArgumentException("Google ID token signature is malformed", failure)
        }
        val expectedSignatureLength = (publicKey.modulus.bitLength() + 7) / 8
        require(signatureBytes.size == expectedSignatureLength) {
            "Google ID token signature size is invalid"
        }

        val verifier = Signature.getInstance("SHA256withRSA")
        verifier.initVerify(publicKey)
        verifier.update((parts[0] + "." + parts[1]).toByteArray(StandardCharsets.US_ASCII))
        require(verifier.verify(signatureBytes)) { "Google ID token signature is invalid" }

        // Claims are not parsed or returned until the JWS signature is trusted.
        GoogleIdTokenClaims.parseVerified(
            idToken = idToken,
            credentialEmail = credentialEmail,
            expectedAudience = expectedAudience,
            expectedNonce = expectedNonce,
            nowEpochSeconds = nowEpochSeconds,
        )
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (network: IOException) {
        throw network
    } catch (failure: GoogleIdTokenVerificationException) {
        throw failure
    } catch (failure: Exception) {
        // Token/claim failures must not look like a malformed OAuth client ID in the UI.
        throw GoogleIdTokenVerificationException(failure)
    }

    companion object {
        private const val MAX_TOKEN_LENGTH = 16 * 1024
        private const val MAX_HEADER_BYTES = 4 * 1024
        private const val MAX_SIGNATURE_ENCODED_CHARS = 1024
        private const val MIN_RSA_BITS = 2048
        private const val MAX_RSA_BITS = 4096
        private val KID_PATTERN = Regex("[A-Za-z0-9_-]{1,128}")

        val default: GoogleIdTokenVerifier by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
            GoogleIdTokenVerifier(GoogleJwksProvider())
        }
    }
}

/**
 * Fetches Google's signing keys over a fixed HTTPS endpoint and caches them only in memory.
 * Unknown key IDs trigger one bounded refresh to handle Google's key rotation.
 */
internal class GoogleJwksProvider(
    client: OkHttpClient = OkHttpClient(),
    private val jwksUrl: HttpUrl = GOOGLE_JWKS_URL,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : GooglePublicKeyProvider {
    private val client = client.newBuilder()
        .proxy(Proxy.NO_PROXY)
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(8, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .cookieJar(CookieJar.NO_COOKIES)
        .authenticator(Authenticator.NONE)
        .proxyAuthenticator(Authenticator.NONE)
        .build()

    private val mutex = Mutex()
    @Volatile private var cached: CachedKeys? = null
    private var lastUnknownKid: String? = null
    private var lastUnknownKidRefreshAtMillis = Long.MIN_VALUE

    init {
        require(isAllowedJwksUrl(jwksUrl)) { "Google signing-key endpoint is not allowed" }
    }

    override suspend fun keyFor(kid: String): PublicKey = mutex.withLock {
        require(KID_PATTERN.matches(kid)) { "Google signing key ID is invalid" }
        val now = nowMillis()
        val current = cached
        if (current != null && now < current.expiresAtMillis) {
            current.keys[kid]?.let {
                lastUnknownKid = null
                lastUnknownKidRefreshAtMillis = Long.MIN_VALUE
                return@withLock it
            }
            if (lastUnknownKid == kid && lastUnknownKidRefreshAtMillis != Long.MIN_VALUE &&
                now - lastUnknownKidRefreshAtMillis < UNKNOWN_KID_REFRESH_INTERVAL_MS
            ) {
                throw IllegalArgumentException("Google signing key is unknown")
            }
        }

        val refreshed = fetchKeys()
        cached = refreshed
        val key = refreshed.keys[kid] ?: run {
            lastUnknownKid = kid
            lastUnknownKidRefreshAtMillis = nowMillis()
            throw IllegalArgumentException("Google signing key is unknown")
        }
        lastUnknownKid = null
        lastUnknownKidRefreshAtMillis = Long.MIN_VALUE
        key
    }

    private suspend fun fetchKeys(): CachedKeys {
        val request = Request.Builder()
            .url(jwksUrl)
            .header("Accept", "application/json")
            .header("User-Agent", "Folio/1.0 (Android)")
            .get()
            .build()
        val response = execute(request)
        return response.use {
            require(it.code == 200) { "Google signing keys could not be retrieved" }
            require(it.request.url == jwksUrl) { "Google signing key endpoint changed unexpectedly" }
            val body = it.body ?: throw IllegalArgumentException("Google signing key response is empty")
            val mediaType = body.contentType()
            require(mediaType?.type == "application" && mediaType.subtype == "json") {
                "Google signing key response is not JSON"
            }
            val json = String(readBounded(body), StandardCharsets.UTF_8)
            val keys = parseKeys(json)
            val now = nowMillis()
            CachedKeys(keys, now + cacheTtlMillis(it.header("Cache-Control"), it.header("Age")))
        }
    }

    private suspend fun execute(request: Request): Response = suspendCancellableCoroutine { continuation ->
        val call = client.newCall(request)
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, failure: IOException) {
                if (continuation.isActive) continuation.resumeWithException(failure)
            }

            override fun onResponse(call: Call, response: Response) {
                if (continuation.isActive) continuation.resume(response) else response.close()
            }
        })
    }

    private fun readBounded(body: ResponseBody): ByteArray {
        val declaredLength = body.contentLength()
        require(declaredLength == -1L || declaredLength in 1..MAX_JWKS_BODY_BYTES.toLong()) {
            "Google signing key response size is invalid"
        }
        val output = ByteArrayOutputStream(
            if (declaredLength in 1..MAX_JWKS_BODY_BYTES.toLong()) declaredLength.toInt() else 4096,
        )
        body.byteStream().use { input ->
            val buffer = ByteArray(4096)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_JWKS_BODY_BYTES) { "Google signing key response is too large" }
                output.write(buffer, 0, count)
            }
        }
        return output.toByteArray().also {
            require(it.isNotEmpty()) { "Google signing key response is empty" }
        }
    }

    private fun parseKeys(json: String): Map<String, PublicKey> {
        val array = JSONObject(json).optJSONArray("keys")
            ?: throw IllegalArgumentException("Google signing key set is malformed")
        require(array.length() in 1..MAX_JWK_KEYS) { "Google signing key count is invalid" }
        val result = linkedMapOf<String, PublicKey>()
        for (index in 0 until array.length()) {
            val jwk = array.optJSONObject(index)
                ?: throw IllegalArgumentException("Google signing key entry is malformed")
            if (jwk.opt("kty") != "RSA" ||
                jwk.opt("use") != "sig" ||
                jwk.opt("alg") != "RS256"
            ) continue

            val kid = jwk.opt("kid") as? String ?: ""
            require(KID_PATTERN.matches(kid)) { "Google signing key ID is invalid" }
            val modulusBytes = decodeJwkInteger(jwk.opt("n") as? String ?: "", 256..512)
            val exponentBytes = decodeJwkInteger(jwk.opt("e") as? String ?: "", 1..8)
            val modulus = BigInteger(1, modulusBytes)
            val exponent = BigInteger(1, exponentBytes)
            require(modulus.bitLength() in MIN_RSA_BITS..MAX_RSA_BITS && modulus.testBit(0)) {
                "Google RSA modulus size is invalid"
            }
            require(
                exponent > BigInteger.ONE && exponent.bitLength() <= 32 &&
                    exponent.testBit(0) && exponent < modulus,
            ) {
                "Google RSA exponent is invalid"
            }
            val key = KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(modulus, exponent))
            require(result.put(kid, key) == null) { "Google signing key ID is duplicated" }
        }
        require(result.isNotEmpty()) { "Google signing key set contains no supported RSA keys" }
        return result
    }

    private fun decodeJwkInteger(value: String, decodedSize: IntRange): ByteArray {
        require(value.isNotBlank() && value.length <= 1024 && '=' !in value) {
            "Google signing key integer is malformed"
        }
        val bytes = Base64.getUrlDecoder().decode(value)
        require(bytes.size in decodedSize) { "Google signing key integer size is invalid" }
        return bytes
    }

    private fun cacheTtlMillis(cacheControl: String?, ageHeader: String?): Long {
        val directives = cacheControl.orEmpty().split(',').map { it.trim() }
        fun directiveName(value: String) = value.substringBefore('=').trim().lowercase(Locale.ROOT)
        if (directives.any { directiveName(it) == "no-store" || directiveName(it) == "no-cache" }) {
            return 0L
        }

        val maxAgeDirectives = directives.filter { directiveName(it) == "max-age" }
        if (maxAgeDirectives.size > 1) return 0L
        val maxAge = maxAgeDirectives.singleOrNull()?.let { directive ->
            directive.substringAfter('=', missingDelimiterValue = "")
                .trim().trim('"').toLongOrNull()?.takeIf { it >= 0L }
                ?: return 0L
        } ?: DEFAULT_CACHE_SECONDS
        val age = when {
            ageHeader == null -> 0L
            else -> ageHeader.trim().toLongOrNull()?.takeIf { it >= 0L } ?: return 0L
        }
        return (maxAge - age).coerceAtLeast(0L).coerceAtMost(MAX_CACHE_SECONDS) * 1000L
    }

    private fun isAllowedJwksUrl(url: HttpUrl): Boolean {
        if (url.username.isNotEmpty() || url.password.isNotEmpty() ||
            url.query != null || url.fragment != null
        ) return false
        return (url.isHttps && url.host == "www.googleapis.com" &&
            url.port == 443 && url.encodedPath == "/oauth2/v3/certs") ||
            (!url.isHttps && url.host in LOCAL_TEST_HOSTS && url.encodedPath == "/certs")
    }

    private data class CachedKeys(
        val keys: Map<String, PublicKey>,
        val expiresAtMillis: Long,
    )

    companion object {
        private const val MAX_JWKS_BODY_BYTES = 64 * 1024
        private const val MAX_JWK_KEYS = 16
        private const val DEFAULT_CACHE_SECONDS = 300L
        private const val MAX_CACHE_SECONDS = 24 * 60 * 60L
        private const val UNKNOWN_KID_REFRESH_INTERVAL_MS = 60_000L
        private const val MIN_RSA_BITS = 2048
        private const val MAX_RSA_BITS = 4096
        private val KID_PATTERN = Regex("[A-Za-z0-9_-]{1,128}")
        private val LOCAL_TEST_HOSTS = setOf("localhost", "127.0.0.1", "::1")
        private val GOOGLE_JWKS_URL = "https://www.googleapis.com/oauth2/v3/certs".toHttpUrl()
    }
}
