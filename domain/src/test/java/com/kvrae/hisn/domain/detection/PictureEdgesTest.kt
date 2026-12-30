package com.kvrae.hisn.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PictureEdgesTest {
    private val picture = Region(0, 200, 360, 500)

    /** A white page with a [photo] on it, whose colours all differ a little, and a line of words above it. */
    private fun page(photo: Region) = PictureEdges(IntArray(360 * 800) { i ->
        val x = i % 360
        val y = i / 360
        when {
            x in photo.left until photo.right && y in photo.top until photo.bottom -> (x * 31 + y * 17) % 200 * 0x010101
            y in 150..160 && x % 5 < 2 -> 0
            else -> 0xFFFFFF
        }
    }, 360, 800)

    @Test fun findsTheWholePictureAroundSomeone() =
        assertEquals(picture, page(picture).around(Region(100, 250, 200, 480)))

    @Test fun findsASmallPictureBesideOthers() {
        val small = Region(20, 200, 170, 350)
        assertEquals(small, page(small).around(Region(60, 220, 120, 350)))
    }

    @Test fun worksIfTheAreaReachesOutOfThePicture() =
        assertEquals(picture, page(picture).around(Region(100, 180, 200, 520)))

    @Test fun aPictureEndsWhereTheScreenDoes() {
        val cut = Region(0, 600, 360, 800)
        assertEquals(cut, page(cut).around(Region(100, 650, 200, 800)))
    }

    @Test fun nothingIsKnownIfAPictureFillsTheScreen() =
        assertNull(page(Region(0, 0, 360, 800)).around(Region(100, 250, 200, 480)))
}
