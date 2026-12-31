package com.kvrae.hisn.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PictureEdgesTest {
    private val picture = Region(0, 200, 360, 500)

    /** A white page with [photos] on it, whose colours all differ a little, and a line of words above them. */
    private fun page(vararg photos: Region) = PictureEdges(IntArray(360 * 800) { i ->
        val x = i % 360
        val y = i / 360
        when {
            photos.any { x in it.left until it.right && y in it.top until it.bottom } -> (x * 31 + y * 17) % 200 * 0x010101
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

    @Test fun findsAllPicturesOfAGrid() {
        val grid = List(6) { Region(it % 3 * 121, 200 + it / 3 * 121, it % 3 * 121 + 118, 318 + it / 3 * 121) }
        assertEquals(grid, page(*grid.toTypedArray()).all(60))
    }

    @Test fun findsPicturesOfDifferentHeightsSideBySide() {
        val left = Region(8, 200, 176, 500)
        val right = listOf(Region(184, 200, 352, 340), Region(184, 350, 352, 700))
        assertEquals(listOf(left) + right, page(left, *right.toTypedArray()).all(60))
    }

    @Test fun wordsAreNoPictures() = assertEquals(emptyList<Region>(), page().all(60))

    @Test fun nothingIsFoundWithoutAPlainColour() =
        assertEquals(emptyList<Region>(), page(Region(0, 0, 360, 800)).all(60))

    @Test fun nothingIsKnownIfAPictureFillsTheScreen() =
        assertNull(page(Region(0, 0, 360, 800)).around(Region(100, 250, 200, 480)))
}
