package com.kvrae.faraj

import com.kvrae.faraj.detection.decodeFaces
import com.kvrae.faraj.domain.detection.Face
import com.kvrae.faraj.domain.detection.Region
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ln

class FaceDecoderTest {
    /** 64x32 pixels: 8x4 cells of 8, then 4x2 of 16, then 2x1 of 32. */
    private val output = FloatArray((32 + 8 + 2) * 5)

    private fun put(cell: Int, score: Float, x: Float, y: Float, width: Float, height: Float) =
        floatArrayOf(score * score, x, y, ln(width), ln(height)).copyInto(output, cell * 5)

    @Test fun readsBoxFromEveryStride() {
        put(8 + 2, .9f, .5f, .5f, 1f, 2f)      // stride 8, row 1, column 2
        put(32 + 8 + 1, .8f, .5f, .5f, 1f, 1f) // stride 32, column 1
        val faces = decodeFaces(output, 64, 32, .5f)
        assertEquals(2, faces.size)
        with(faces[0]) {
            assertEquals(.9f, score, 1e-4f)
            assertEquals(16f, left, 1e-3f); assertEquals(24f, right, 1e-3f)
            assertEquals(4f, top, 1e-3f); assertEquals(20f, bottom, 1e-3f)
        }
        assertEquals(32f, faces[1].left, 1e-3f)
    }

    @Test fun mergesDuplicatesAndDropsDoubtful() {
        put(0, .7f, .5f, .5f, 2f, 2f)
        put(1, .9f, -.4f, .5f, 2f, 2f) // nearly the same place
        put(20, .4f, .5f, .5f, 1f, 1f)
        assertEquals(listOf(.9f), decodeFaces(output, 64, 32, .5f).map { Math.round(it.score * 10) / 10f })
        assertTrue(decodeFaces(FloatArray(output.size), 64, 32, .5f).isEmpty())
    }

    @Test fun surroundingsAreScaledAndStayOnScreen() {
        assertEquals(Region(110, 100, 490, 520), Face(1f, 100f, 100f, 200f, 200f).surroundings(.5f, 1000, 1000))
        assertEquals(Region(0, 0, 29, 32), Face(1f, 0f, 0f, 20f, 20f).surroundings(1f, 100, 100))
        assertNull(Face(1f, 200f, 0f, 220f, 20f).surroundings(1f, 100, 100))
    }
}
