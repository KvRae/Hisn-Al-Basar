package com.kvrae.hisn.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LookAreasTest {
    private fun areas(vararg pictures: Region, thorough: Boolean = false) =
        lookAreas(pictures.toList(), 720, 1600, thorough)

    @Test fun withoutPicturesTheWholeScreenIsLookedAt() {
        assertEquals(scanRegions(720, 1600, false), areas())
        assertEquals(scanRegions(720, 1600, true), areas(thorough = true))
    }

    @Test fun theLargestPictureComesFirst() {
        val small = Region(0, 100, 340, 400)
        val large = Region(0, 420, 720, 1000)
        assertEquals(listOf(large, small), areas(small, large).take(2))
    }

    @Test fun areasFullOfPicturesNeedNoSecondLook() {
        val upper = Region(0, 0, 720, 790)
        val lower = Region(0, 800, 720, 1600)
        assertEquals(setOf(upper, lower), areas(upper, lower).toSet())
    }

    @Test fun whatThePicturesLeaveOutIsLookedAtToo() {
        val top = Region(0, 0, 720, 500)
        assertTrue(Region(0, 880, 720, 1600) in areas(top))
        assertFalse(Region(0, 0, 720, 720) in areas(top))
    }

    @Test fun aLongPictureIsCutIntoSquares() {
        val strip = Region(0, 100, 720, 1580)
        val pieces = areas(strip)
        assertEquals(strip, pieces.first())
        assertTrue(Region(0, 100, 720, 820) in pieces && Region(0, 860, 720, 1580) in pieces)
    }

    @Test fun noPictureIsForgottenIfThereAreVeryMany() {
        val many = List(40) { Region(it % 5 * 144, it / 5 * 200, it % 5 * 144 + 140, it / 5 * 200 + 196) }
        assertTrue(areas(*many.toTypedArray()).containsAll(scanRegions(720, 1600, false)))
    }

    @Test fun aVideoAndItsPictureAreTheSame() {
        assertTrue(Region(0, 400, 720, 805).matches(Region(0, 404, 720, 800)))
        assertFalse(Region(0, 400, 720, 805).matches(Region(0, 400, 360, 805)))
    }
}
