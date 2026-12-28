package com.kvrae.hisn.domain.waiting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinRulesTest {
    private val minute = 60_000L

    @Test fun arabicAndLatinDigitsAreTheSamePin() {
        assertEquals("1234", PinRules.clean("١٢٣٤"))
        assertEquals("1234", PinRules.clean("12 34"))
        assertEquals("12345678", PinRules.clean("123456789"))
    }

    @Test fun needsAtLeastFourDigits() {
        assertFalse(PinRules.isValid("123"))
        assertTrue(PinRules.isValid("1234"))
    }

    @Test fun guessingGetsSlow() {
        assertTrue(PinRules.canTry(4, 0, 1))
        assertFalse(PinRules.canTry(5, 0, 14 * minute))
        assertTrue(PinRules.canTry(5, 0, 15 * minute))
        assertFalse(PinRules.canTry(6, 15 * minute, 16 * minute))
    }
}
