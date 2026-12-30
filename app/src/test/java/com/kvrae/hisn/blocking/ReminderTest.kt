package com.kvrae.hisn.blocking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderTest {
    private val shown = List(500) { Reminder.next() }

    @Test
    fun `never the same twice in a row`() = assertTrue(shown.zipWithNext().none { (one, other) -> one == other })

    @Test
    fun `each one comes up`() = assertEquals(Reminder.entries.toSet(), shown.toSet())
}
