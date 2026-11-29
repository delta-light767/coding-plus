package com.codingplus.app.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

enum class VerificationResult {
    SUCCESS, INVALID, LOCKED_OUT, NOT_CONFIGURED
}

/**
 * Stores only keyed verifiers, never the gesture or recovery code itself.
 * The HMAC key is non-exportable and held by Android Keystore.
 */
class SecurityRepository(context: Context) {
    private val preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val isConfigured: Boolean
        get() = preferences.getBoolean(KEY_CONFIGURED, false) &&
            preferences.contains(KEY_PATTERN_VERIFIER)

    val hasRecoveryCode: Boolean
        get() = preferences.contains(KEY_RECOVERY_VERIFIER)

    fun lockoutRemainingMs(nowMillis: Long = System.currentTimeMillis()): Long =
        (preferences.getLong(KEY_LOCKOUT_UNTIL, 0L) - nowMillis).coerceAtLeast(0L)

    fun failedAttempts(): Int = preferences.getInt(KEY_FAILED_ATTEMPTS, 0)

    fun saveNewPattern(pattern: List<Int>) {
        require(PatternRules.isValid(pattern)) { "Use at least four different pattern points" }
        val salt = randomBytes(SALT_BYTES)
        val digest = verifier("pattern", salt, PatternRules.encode(pattern).toByteArray(Charsets.UTF_8))
        check(preferences.edit()
            .putString(KEY_PATTERN_SALT, encode(salt))
            .putString(KEY_PATTERN_VERIFIER, encode(digest))
            .putBoolean(KEY_CONFIGURED, true)
            .commit()) { "Could not save security settings" }
        clearFailures()
    }

    fun verifyPattern(pattern: List<Int>, nowMillis: Long = System.currentTimeMillis()): VerificationResult {
        if (!isConfigured) return VerificationResult.NOT_CONFIGURED
        if (lockoutRemainingMs(nowMillis) > 0L) return VerificationResult.LOCKED_OUT
        if (!PatternRules.isValid(pattern)) return failed(nowMillis)
        val salt = decode(preferences.getString(KEY_PATTERN_SALT, null)) ?: return VerificationResult.NOT_CONFIGURED
        val expected = decode(preferences.getString(KEY_PATTERN_VERIFIER, null)) ?: return VerificationResult.NOT_CONFIGURED
        val actual = verifier("pattern", salt, PatternRules.encode(pattern).toByteArray(Charsets.UTF_8))
        return if (MessageDigest.isEqual(expected, actual)) succeeded() else failed(nowMillis)
    }

    /** Generates a high-entropy recovery code. Only its keyed verifier is persisted. */
    fun createRecoveryCode(): String {
        check(isConfigured) { "Set a pattern before creating a recovery code" }
        val raw = randomBytes(RECOVERY_BYTES)
        val code = encode(raw)
        val salt = randomBytes(SALT_BYTES)
        val digest = verifier("recovery", salt, PatternRules.normalizeRecoveryCode(code).toByteArray(Charsets.UTF_8))
        check(preferences.edit()
            .putString(KEY_RECOVERY_SALT, encode(salt))
            .putString(KEY_RECOVERY_VERIFIER, encode(digest))
            .commit()) { "Could not save recovery verifier" }
        return code.chunked(4).joinToString("-")
    }

    fun verifyRecoveryCode(code: String, nowMillis: Long = System.currentTimeMillis()): VerificationResult {
        if (!hasRecoveryCode) return VerificationResult.NOT_CONFIGURED
        if (lockoutRemainingMs(nowMillis) > 0L) return VerificationResult.LOCKED_OUT
        val normalized = PatternRules.normalizeRecoveryCode(code)
        if (normalized.length < 20) return failed(nowMillis)
        val salt = decode(preferences.getString(KEY_RECOVERY_SALT, null)) ?: return VerificationResult.NOT_CONFIGURED
        val expected = decode(preferences.getString(KEY_RECOVERY_VERIFIER, null)) ?: return VerificationResult.NOT_CONFIGURED
        val actual = verifier("recovery", salt, normalized.toByteArray(Charsets.UTF_8))
        return if (MessageDigest.isEqual(expected, actual)) succeeded() else failed(nowMillis)
    }

    private fun failed(nowMillis: Long): VerificationResult {
        val count = failedAttempts() + 1
        val delay = LockoutPolicy.delayAfterFailure(count)
        val until = if (delay > 0L) nowMillis + delay else 0L
        preferences.edit()
            .putInt(KEY_FAILED_ATTEMPTS, count)
            .putLong(KEY_LOCKOUT_UNTIL, until)
            .commit()
        return if (delay > 0L) VerificationResult.LOCKED_OUT else VerificationResult.INVALID
    }

    private fun succeeded(): VerificationResult {
        clearFailures()
        return VerificationResult.SUCCESS
    }

    private fun clearFailures() {
        preferences.edit()
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
    }

    private fun verifier(purpose: String, salt: ByteArray, value: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(hmacKey())
        mac.update(purpose.toByteArray(Charsets.UTF_8))
        mac.update(0.toByte())
        mac.update(salt)
        mac.update(0.toByte())
        return mac.doFinal(value)
    }

    private fun hmacKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            ).setDigests(KeyProperties.DIGEST_SHA256).build()
        )
        return generator.generateKey()
    }

    private fun randomBytes(size: Int): ByteArray = ByteArray(size).also { SecureRandom().nextBytes(it) }

    private fun encode(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private fun decode(value: String?): ByteArray? =
        value?.let { runCatching { Base64.decode(it, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING) }.getOrNull() }

    companion object {
        private const val PREFS_NAME = "coding_plus_security_v2"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "coding_plus_auth_hmac_v2"
        private const val KEY_CONFIGURED = "configured"
        private const val KEY_PATTERN_SALT = "pattern_salt"
        private const val KEY_PATTERN_VERIFIER = "pattern_verifier"
        private const val KEY_RECOVERY_SALT = "recovery_salt"
        private const val KEY_RECOVERY_VERIFIER = "recovery_verifier"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "lockout_until"
        private const val SALT_BYTES = 16
        private const val RECOVERY_BYTES = 18
    }
}
