package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region
import org.junit.Assert.assertEquals
import org.junit.Test

class MovingPatchTest {
    private val middle = Region(100, 600, 300, 1000)
    private val cutOff = Region(100, 1200, 300, 1600)

    private fun Region.after(y: Int, ahead: Int = 0) = after(Shift(0, y), Shift(0, ahead), screenHeight = 1600)

    @Test fun keepsItsSizeOnTheWay() = assertEquals(Region(100, 100, 300, 500), middle.after(-500))

    @Test fun reachesOnlyALittleAhead() {
        assertEquals(Region(100, 470, 300, 900), middle.after(-100, ahead = -30))
        assertEquals(Region(100, 420, 300, 900), middle.after(-100, ahead = -900))
    }

    @Test fun growsWithWhoeverComesIntoView() = assertEquals(Region(100, 1100, 300, 1600), cutOff.after(-100))

    @Test fun neverFillsTheScreen() = assertEquals(Region(100, 200, 300, 700), cutOff.after(-1000))

    @Test fun growsUpwardsToo() = assertEquals(Region(0, 1000, 200, 1500), Region(0, 0, 200, 400).after(1100))

    @Test fun staysShortWhenTheEdgeComesNearer() = assertEquals(Region(100, 1300, 300, 1700), cutOff.after(100))
}
