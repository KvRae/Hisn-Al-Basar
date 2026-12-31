package com.kvrae.hisn.domain.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class DaylightTest {
    @Test
    fun `without a choice it goes with the phone`() {
        assertTrue(Daylight.PHONE.isNight(phone = true))
        assertFalse(Daylight.PHONE.isNight(phone = false))
    }

    @Test
    fun `turning always gives the other one`() {
        for (now in Daylight.entries) for (phone in listOf(true, false))
            assertEquals(!now.isNight(phone), now.turned(phone).isNight(phone))
    }

    @Test
    fun `turning twice goes with the phone again`() {
        assertEquals(Daylight.NIGHT, Daylight.PHONE.turned(phone = false))
        assertEquals(Daylight.PHONE, Daylight.NIGHT.turned(phone = false))
        assertEquals(Daylight.DAY, Daylight.PHONE.turned(phone = true))
    }
}
