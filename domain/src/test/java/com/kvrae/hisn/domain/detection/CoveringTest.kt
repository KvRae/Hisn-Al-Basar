package com.kvrae.hisn.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Test

class CoveringTest {
    private val picture = Region(0, 400, 720, 1000)
    private fun cover(vararg people: Region, whole: Boolean = false, picture: Region? = this.picture) =
        covering(people.toList(), 720L * 1600, whole) { picture }

    @Test fun wordsBesideSomeoneStayReadable() {
        val someone = Region(50, 500, 250, 900)
        assertEquals(listOf(someone), cover(someone))
    }

    @Test fun whoeverFillsThePictureTakesItAlong() =
        assertEquals(listOf(picture), cover(Region(100, 380, 650, 1050)))

    @Test fun coversTheWholePictureIfWanted() =
        assertEquals(listOf(picture), cover(Region(50, 500, 250, 900), whole = true))

    @Test fun nothingReachesOutOfThePicture() =
        assertEquals(listOf(Region(50, 700, 250, 1000)), cover(Region(50, 700, 250, 1100)))

    @Test fun neverCoversMostOfTheScreenByItself() {
        val someone = Region(50, 200, 700, 1500)
        assertEquals(listOf(someone), cover(someone, picture = Region(0, 0, 720, 1550)))
    }

    @Test fun withoutAPictureOnlyPeopleAreCovered() {
        val someone = Region(100, 380, 650, 1050)
        assertEquals(listOf(someone), cover(someone, whole = true, picture = null))
    }

    @Test fun leavesNoGapBetweenPeopleSideBySide() = assertEquals(
        listOf(Region(50, 500, 370, 900)), cover(Region(50, 500, 200, 900), Region(220, 510, 370, 890))
    )

    @Test fun leavesTheSpaceBetweenPeopleFarApart() {
        val people = arrayOf(Region(0, 500, 150, 900), Region(500, 500, 650, 900))
        assertEquals(people.toList(), cover(*people))
    }
}
