package com.kvrae.hisn.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettlingTest {
    private val person = Region(100, 100, 300, 500)

    @Test fun knowsTheSamePersonAgain() {
        assertTrue(person.isAbout(Region(110, 90, 320, 480)))
        assertFalse(person.isAbout(Region(290, 100, 490, 500)))
        assertFalse(person.isAbout(Region(400, 100, 600, 500)))
    }

    @Test fun growsAtOnce() {
        val larger = Region(50, 80, 350, 600)
        assertEquals(larger, larger.settlingFrom(person, 0f))
    }

    @Test fun shrinksGently() {
        val smaller = Region(120, 120, 280, 400)
        assertEquals(person, smaller.settlingFrom(person, 0f))
        assertEquals(Region(110, 110, 290, 450), smaller.settlingFrom(person, .5f))
        assertEquals(smaller, smaller.settlingFrom(person, 1f))
    }
}
