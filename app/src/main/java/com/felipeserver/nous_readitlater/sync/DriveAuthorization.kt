package com.felipeserver.nous_readitlater.sync

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.accounts.Account
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import java.security.SecureRandom
import java.util.Base64
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GoogleSignIn(val email: String, val subject: String)
sealed interface DriveAuthorizationResult {
    data class Granted(val accessToken: String) : DriveAuthorizationResult
    data class RequiresUserConsent(val pendingIntent: IntentSender) : DriveAuthorizationResult
}

/** Sign-in and Drive authorization are deliberately separate user-visible steps. */
object DriveAuthorization {
    const val APP_DATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private val appDataScope = Scope(APP_DATA_SCOPE)
    private val idTokenVerifier = GoogleIdTokenVerifier.default
    private val nonceRandom = SecureRandom()

    suspend fun signIn(activity: Activity, webClientId: String): GoogleSignIn {
        val clientId = webClientId.trim()
        require(GoogleAuthDiagnostics.isWebClientId(clientId)) { "Invalid Google OAuth client ID format" }
        // This is the explicit Sign in with Google button flow, not One Tap.
        val nonce = createSignInNonce()
        val option = GetSignInWithGoogleOption.Builder(clientId)
            .setNonce(nonce)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val credential = CredentialManager.create(activity).getCredential(activity, request).credential
        check(credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            "Unexpected Google credential type"
        }
        val google = GoogleIdTokenCredential.createFrom(credential.data)
        val identity = idTokenVerifier.verify(
            google.idToken, google.id, clientId, expectedNonce = nonce,
        )
        return GoogleSignIn(identity.email, identity.subject)
    }

    /** Requests appDataFolder access. Resolve RequiresUserConsent.pendingIntent in the foreground UI. */
    suspend fun authorize(context: Context, account: DriveAccount): DriveAuthorizationResult {
        val request = AuthorizationRequest.builder().setAccount(Account(account.email, "com.google"))
            .setRequestedScopes(listOf(appDataScope)).build()
        val result = Identity.getAuthorizationClient(context).authorize(request).awaitResult()
        return result.asDriveAuthorization()
    }

    /** Call with the result Intent after the consent PendingIntent completes. */
    fun authorizationResultFromIntent(context: Context, data: Intent): DriveAuthorizationResult =
        Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data).asDriveAuthorization()

    private fun createSignInNonce(): String {
        val bytes = ByteArray(32)
        nonceRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun AuthorizationResult.asDriveAuthorization(): DriveAuthorizationResult =
        if (hasResolution()) DriveAuthorizationResult.RequiresUserConsent(checkNotNull(pendingIntent).intentSender)
        else DriveAuthorizationResult.Granted(checkNotNull(accessToken))

    private suspend fun com.google.android.gms.tasks.Task<AuthorizationResult>.awaitResult(): AuthorizationResult =
        suspendCancellableCoroutine { continuation ->
            addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
            addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
        }
}
