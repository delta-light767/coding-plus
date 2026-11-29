package com.codingplus.app.security

/**
 * Persistent app-level throttling. Android biometric lockout remains separate.
 * Clearing app data can reset this local policy; it is not a replacement for OS security.
 */
object LockoutPolicy {
    fun delayAfterFailure(failureCount: Int): Long = when {
        failureCount >= 10 -> 15 * 60 * 1000L
        failureCount >= 8 -> 5 * 60 * 1000L
        failureCount >= 5 -> 30 * 1000L
        else -> 0L
    }
}
