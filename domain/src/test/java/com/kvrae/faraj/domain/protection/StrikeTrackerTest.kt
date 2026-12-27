package com.kvrae.faraj.domain.protection

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrikeTrackerTest {
    @Test fun locksAfterThreeStrikesThenUnlocks() {
        val t = StrikeTracker(maxStrikes = 3, windowMs = 100, shortLockMs = 5, longLockMs = 50)
        t.record("a", 0)
        assertTrue(t.isLocked("a", 4))
        assertFalse(t.isLocked("a", 5))
        t.record("a", 10)
        assertFalse(t.isLocked("a", 16))
        t.record("a", 20)
        assertTrue(t.isLocked("a", 69))
        assertFalse(t.isLocked("b", 21))
        assertFalse(t.isLocked("a", 70))
    }

    @Test fun oldStrikesExpire() {
        val t = StrikeTracker(maxStrikes = 2, windowMs = 100, shortLockMs = 5, longLockMs = 50)
        t.record("a", 0); t.record("a", 100)
        assertFalse(t.isLocked("a", 106))
    }
}
