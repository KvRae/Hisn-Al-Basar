package com.kvrae.faraj

import com.kvrae.faraj.blocking.StrikeTracker
import com.kvrae.faraj.setup.SetupStep
import com.kvrae.faraj.setup.stepsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionTest {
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

    @Test fun setupOnlyShowsStepsThePhoneNeeds() {
        assertEquals(
            listOf(SetupStep.ACCESSIBILITY, SetupStep.NOTIFICATIONS, SetupStep.AUTOSTART, SetupStep.BATTERY),
            stepsFor(needsCapture = false, xiaomi = true)
        )
        assertEquals(
            listOf(SetupStep.ACCESSIBILITY, SetupStep.SCREEN_CAPTURE, SetupStep.NOTIFICATIONS, SetupStep.BATTERY),
            stepsFor(needsCapture = true, xiaomi = false)
        )
    }

    @Test fun oldStrikesExpire() {
        val t = StrikeTracker(maxStrikes = 2, windowMs = 100, shortLockMs = 5, longLockMs = 50)
        t.record("a", 0); t.record("a", 100)
        assertFalse(t.isLocked("a", 106))
    }
}
