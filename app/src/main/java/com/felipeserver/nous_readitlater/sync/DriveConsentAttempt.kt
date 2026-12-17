package com.felipeserver.nous_readitlater.sync

internal data class DriveConsentAttempt(
    val id: String,
    val account: DriveAccount,
    val expectedActiveAccountId: String?,
    val expectedGeneration: Long,
) {
    fun isCurrent(callbackId: String, activeAccountId: String?, generation: Long): Boolean =
        id.isNotBlank() && id == callbackId &&
            expectedActiveAccountId == activeAccountId &&
            expectedGeneration == generation
}

internal data class DriveSessionIdentity(val accountId: String, val generation: Long) {
    fun matches(accountId: String, generation: Long): Boolean =
        this.accountId == accountId && this.generation == generation
}

internal object DriveSessionGeneration {
    fun next(current: Long): Long {
        require(current >= 0L) { "Invalid Drive session generation" }
        return Math.addExact(current, 1L)
    }
}
