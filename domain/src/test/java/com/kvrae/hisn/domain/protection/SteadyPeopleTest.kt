package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SteadyPeopleTest {
    private val people = SteadyPeople()
    private val someone = Region(100, 400, 300, 800)

    /** A page with a pattern on it, [scrolled] up so far, and all of it [brighter]. */
    private fun look(vararg found: Region, scrolled: Int = 0, told: Int = scrolled, brighter: Int = 0, cover: (List<Region>) -> List<Region> = { it }): List<Region> =
        people.after(found.toList(), Whereabouts(Shift(0, -told)), 720, 1600, { x, y ->
            if (x !in 0 until 720 || y !in 0 until 1600) null
            else ((x / 90 * 37 + (y + scrolled) / 90 * 53) % 100 + brighter) * 0x010101
        }, cover)

    @Test fun staysOnTheSamePictureWhateverOneLookSays() {
        assertEquals(listOf(someone), look(someone))
        repeat(10) { assertEquals(listOf(someone), look()) }
        assertFalse("nothing to look for", people.isUnsure)
    }

    @Test fun goesAlongWithThePage() {
        look(someone)
        assertEquals(listOf(Region(100, 280, 300, 680)), look(scrolled = 120))
        assertEquals("cut off", listOf(Region(100, 0, 300, 300)), look(scrolled = 500))
        assertEquals("gone", emptyList<Region>(), look(scrolled = 900))
        assertEquals("forgotten", emptyList<Region>(), look())
    }

    @Test fun waitsForAFewLooksInAMovingPicture() {
        look(someone)
        repeat(2) {
            assertEquals(listOf(someone), look(brighter = 30))
            assertTrue(people.isUnsure)
        }
        assertEquals(emptyList<Region>(), look(brighter = 30))
        assertFalse(people.isUnsure)
    }

    @Test fun followsSomeoneInAMovingPicture() {
        look(someone)
        val next = Region(140, 400, 340, 800)
        assertEquals(listOf(next), look(next, brighter = 30))
    }

    @Test fun anotherPictureStartsAnew() {
        look(someone)
        assertEquals(emptyList<Region>(), look(brighter = 120))
    }

    @Test fun keepsAllOfSomeoneFoundInPart() {
        look(someone)
        assertEquals(listOf(someone), look(Region(100, 400, 300, 600)))
        assertEquals(listOf(Region(100, 400, 300, 900)), look(Region(100, 400, 300, 900)))
    }

    @Test fun theLastBitOfACoveredPictureStaysCovered() {
        val picture = Region(0, 300, 720, 1000)
        assertEquals(listOf(picture), look(someone) { listOf(picture) })
        assertEquals(listOf(Region(0, 0, 720, 60)), look(scrolled = 940))
        assertEquals(emptyList<Region>(), look(scrolled = 1010))
    }

    @Test fun remembersNothingBesideThePicture() {
        val picture = Region(0, 300, 720, 750)
        assertEquals(listOf(picture), look(someone) { listOf(picture) })
        assertEquals(listOf(Region(0, 0, 720, 50)), look(scrolled = 700))
    }

    @Test fun findsAPictureThatWentFurtherThanTheAppSaid() {
        look(someone)
        val area = look(scrolled = 200, told = 136).single()
        assertEquals(200f, area.top.toFloat(), 16f)
    }

    @Test fun forgets() {
        look(someone)
        people.forget()
        assertEquals(emptyList<Region>(), look())
    }
}
