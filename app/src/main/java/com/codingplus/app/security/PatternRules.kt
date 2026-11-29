package com.codingplus.app.security

/** Rules shared by the pattern setup UI and tests. */
object PatternRules {
    fun isValid(pattern: List<Int>): Boolean =
        pattern.size in 4..9 && pattern.all { it in 0..8 } &&
            pattern.distinct().size == pattern.size

    fun encode(pattern: List<Int>): String = pattern.joinToString(",")

    fun normalizeRecoveryCode(value: String): String =
        value.uppercase().filter { it.isLetterOrDigit() }
}
