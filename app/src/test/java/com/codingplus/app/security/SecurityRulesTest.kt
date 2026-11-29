package com.codingplus.app.security

import org.junit.Assert.*
import org.junit.Test

class SecurityRulesTest {
    @Test fun patternRequiresFourToNineUniqueCells() {
        assertFalse(PatternRules.isValid(listOf(1, 2, 3)))
        assertFalse(PatternRules.isValid(listOf(1, 2, 2, 3)))
        assertFalse(PatternRules.isValid(listOf(0, 1, 2, 3, 9)))
        assertTrue(PatternRules.isValid(listOf(0, 1, 4, 8)))
        assertTrue(PatternRules.isValid((0..8).toList()))
    }

    @Test fun recoveryCodeNormalizationIgnoresSeparatorsAndCase() {
        assertEquals("ABCD1234", PatternRules.normalizeRecoveryCode("abcd-1234"))
    }

    @Test fun lockoutEscalatesAtDefinedFailureThresholds() {
        assertEquals(0L, LockoutPolicy.delayAfterFailure(4))
        assertEquals(30_000L, LockoutPolicy.delayAfterFailure(5))
        assertEquals(5 * 60_000L, LockoutPolicy.delayAfterFailure(8))
        assertEquals(15 * 60_000L, LockoutPolicy.delayAfterFailure(10))
    }
}
