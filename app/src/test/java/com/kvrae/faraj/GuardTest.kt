package com.kvrae.faraj

import com.kvrae.faraj.guard.Alert
import com.kvrae.faraj.guard.BreakPolicy
import com.kvrae.faraj.guard.alertFor
import com.kvrae.faraj.guard.appToScan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardTest {
    private val hour = 60 * 60_000L
    private val now = 1_000 * hour

    @Test fun twoBreaksInAnyDay() {
        assertEquals(2, BreakPolicy.left(emptySet(), now))
        assertEquals(1, BreakPolicy.left(setOf(now - hour), now))
        assertEquals(0, BreakPolicy.left(setOf(now - hour, now - 23 * hour), now))
        assertEquals(1, BreakPolicy.left(setOf(now - hour, now - 24 * hour), now))
    }

    @Test fun movingTheClockGivesNoExtraBreak() {
        assertEquals(0, BreakPolicy.left(setOf(now, now + 1), now - 48 * hour))
        assertFalse(BreakPolicy.isOnBreak(now + BreakPolicy.LENGTH_MS, now - hour))
    }

    @Test fun breakEndsAfterFiveMinutes() {
        val until = now + BreakPolicy.LENGTH_MS
        assertTrue(BreakPolicy.isOnBreak(until, now))
        assertTrue(BreakPolicy.isOnBreak(until, until - 1))
        assertFalse(BreakPolicy.isOnBreak(until, until))
    }

    @Test fun warnsOnlyWhenProtectionIsWantedButOff() {
        assertEquals(Alert.STOPPED, alertFor(true, false, 0, now))
        assertEquals(Alert.ON_BREAK, alertFor(true, false, now + 1, now))
        assertEquals(Alert.NONE, alertFor(true, true, now + 1, now))
        assertEquals(Alert.NONE, alertFor(false, false, 0, now))
    }

    @Test fun skippedAppDoesNotShieldItsNeighbour() {
        val skipped = setOf("bank", "settings")
        assertNull(appToScan("bank", listOf("bank"), skipped))
        assertNull(appToScan(null, emptyList(), skipped))
        assertEquals("browser", appToScan("bank", listOf("bank", "browser"), skipped))
        assertEquals("browser", appToScan("browser", listOf("browser", "bank"), skipped))
    }
}
