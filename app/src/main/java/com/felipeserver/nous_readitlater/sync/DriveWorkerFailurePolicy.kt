package com.felipeserver.nous_readitlater.sync

import com.google.android.gms.common.api.ApiException
import java.io.IOException
import kotlinx.coroutines.CancellationException

/** Stable local diagnostics: never persist provider exception messages or arbitrary reasons. */
internal data class DriveWorkerFailure(val status: String, val code: String, val retry: Boolean)

internal object DriveWorkerFailurePolicy {
    private val rateReasons = setOf("rateLimitExceeded", "userRateLimitExceeded", "dailyLimitExceeded")
    private val deniedReasons = setOf("insufficientPermissions", "authError")

    fun classify(error: Exception): DriveWorkerFailure {
        if (error is CancellationException) throw error
        if (error is DriveApiException) {
            val status = error.statusCode
            val code = if (status in 100..599) "HTTP-$status" else "HTTP-UNKNOWN"
            return when {
                status == 429 || status in 500..599 || error.reason in rateReasons ->
                    DriveWorkerFailure("retrying", "$code-TRANSIENT", true)
                status == 401 || (status == 403 && error.reason in deniedReasons) ->
                    DriveWorkerFailure("needs_consent", "$code-AUTH", false)
                else -> DriveWorkerFailure("error", code, false)
            }
        }
        if (error is IOException) return DriveWorkerFailure("retrying", "NETWORK", true)
        if (error is SecurityException) return DriveWorkerFailure("needs_consent", "SECURITY", false)
        val status = generateSequence<Throwable>(error) { it.cause }.take(8)
            .filterIsInstance<ApiException>().firstOrNull()?.statusCode
        return when (status) {
            7, 8, 14, 15 -> DriveWorkerFailure("retrying", "GOOGLE-$status", true)
            4, 6 -> DriveWorkerFailure("needs_consent", "GOOGLE-$status", false)
            10 -> DriveWorkerFailure("error", "GOOGLE-10-CONFIG", false)
            else -> DriveWorkerFailure("error", "UNEXPECTED", false)
        }
    }
}
