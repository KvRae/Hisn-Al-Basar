package com.kvrae.faraj.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanRegionsTest {
    @Test fun smallChangeTouchesOnlyTheAreasAroundIt() {
        val changed = Region(600, 100, 700, 200)
        assertEquals(2, scanRegions(720, 1600, false).count { it.overlaps(changed) })
    }

    @Test fun regionsCoverWholeScreen() {
        for ((w, h) in listOf(1080 to 2400, 2400 to 1080, 540 to 541, 500 to 500, 1 to 3)) {
            for (thorough in listOf(false, true)) {
                val regions = scanRegions(w, h, thorough)
                assertEquals(Region(0, 0, w, h), regions.first())
                assertTrue(regions.all { it.left >= 0 && it.top >= 0 && it.right <= w && it.bottom <= h })
                val tiles = regions.drop(1)
                if (tiles.isEmpty()) continue
                for (x in 0 until w step 7) for (y in 0 until h step 7) assertTrue(
                    "$w x $h misses $x,$y",
                    tiles.any { x in it.left until it.right && y in it.top until it.bottom }
                )
            }
        }
        assertEquals(4, scanRegions(1080, 2400, false).size)
        assertEquals(14, scanRegions(1080, 2400, true).size)
    }
}
