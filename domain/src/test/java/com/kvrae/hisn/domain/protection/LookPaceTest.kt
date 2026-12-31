package com.kvrae.hisn.domain.protection

import org.junit.Assert.assertEquals
import org.junit.Test

class LookPaceTest {
    private val pace = LookPace()

    @Test
    fun `looks again soon while the picture moves`() {
        pace.onLooked(hasChanged = true)
        assertEquals(LookPace.MOVING_MS, pace.waitMs)
        pace.onLooked(hasChanged = false)
        assertEquals(LookPace.IDLE_MS, pace.waitMs)
    }

    @Test
    fun `doesn't hurry when there is nothing to look at`() {
        pace.onLooked(hasChanged = true)
        pace.onStart()
        assertEquals(LookPace.IDLE_MS, pace.waitMs)
    }

    @Test
    fun `slows down on a page that stays the same, until something is reported`() {
        repeat(LookPace.MAX_QUIET_LOOKS) { pace.onLooked(hasChanged = false) }
        assertEquals(LookPace.QUIET_MS, pace.waitMs)
        pace.onReported()
        assertEquals(LookPace.IDLE_MS, pace.waitMs)
    }
}
