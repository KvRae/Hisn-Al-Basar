package com.kvrae.hisn.lock

import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.WaitingTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LockRuleTest {
    private val on = Settings(consented = true, enabled = true, strongLock = true)

    @Test fun isOffUntilSomebodyChoosesIt() {
        assertFalse(LockRule.guards(Settings(consented = true, enabled = true), isAdmin = true))
        assertFalse(Settings().strongLock)
    }

    @Test fun guardsOnlyWithProtectionAndAdmin() {
        assertTrue(LockRule.guards(on, isAdmin = true))
        assertFalse(LockRule.guards(on, isAdmin = false))
        assertFalse(LockRule.guards(on.copy(enabled = false), isAdmin = true))
        assertFalse(LockRule.guards(on.copy(consented = false), isAdmin = true))
    }

    @Test fun turningProtectionOffRemovesTheAdmin() {
        val off = WaitingTime.guard(on, on.copy(enabled = false), now = 0)
        assertFalse(LockRule.holds(off))
        assertEquals(LockStep.REMOVE_ADMIN, LockRule.next(off, isAdmin = true))
    }

    @Test fun followsWhatAndroidSays() {
        assertEquals(LockStep.FORGET_CHOICE, LockRule.next(on, isAdmin = false))
        assertEquals(LockStep.NONE, LockRule.next(on, isAdmin = true))
        assertEquals(LockStep.NONE, LockRule.next(on.copy(strongLock = false), isAdmin = false))
    }

    @Test fun theWayOutStartsWithPrayers() {
        assertNull(LockRule.wayOut(on, stopping = false))
        assertEquals(WayOut.PRAYERS, LockRule.wayOut(on, stopping = true))
    }

    @Test fun theWayOutKeepsTheWaitingTime() {
        val waits = on.copy(waitHours = 24)
        assertEquals(WayOut.QUESTION, LockRule.wayOut(waits, stopping = true))
        val asked = WaitingTime.guard(waits, waits.copy(enabled = false), now = 0)
        assertTrue(LockRule.holds(asked))
        assertEquals(WayOut.WAITING, LockRule.wayOut(asked, stopping = true))
        assertFalse(LockRule.holds(WaitingTime.apply(asked, asked.waiting)))
    }
}
