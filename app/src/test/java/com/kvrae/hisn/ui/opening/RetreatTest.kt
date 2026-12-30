package com.kvrae.hisn.ui.opening

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RetreatTest {
    private val window = Rect(290f, 520f, 308f, 540f)
    private val screens = listOf(Size(390f, 844f), Size(320f, 600f), Size(1280f, 800f))

    private fun Retreat.seen(near: Float) =
        Rect(window.topLeft * zoom(near) + shift(near), window.size * zoom(near))

    @Test
    fun `first the whole window is in the middle of the screen`() = screens.forEach {
        val seen = Retreat(window, it).seen(1f)
        assertEquals(it.width / 2, seen.center.x, .1f)
        assertEquals(it.height / 2, seen.center.y, .1f)
        assertTrue(seen.width <= it.width * .85f && seen.height <= it.height * .63f)
        assertTrue(seen.width >= it.width * .3f)
    }

    @Test
    fun `in the end the land is as it is`() = screens.forEach {
        assertEquals(window, Retreat(window, it).seen(0f))
    }

    @Test
    fun `the camera never sees beyond the land`() = screens.forEach {
        val retreat = Retreat(window, it)
        for (i in 0..50) {
            // The land is drawn half a screen beyond every side.
            val zoom = retreat.zoom(i / 50f)
            val shift = retreat.shift(i / 50f)
            assertTrue(shift.x - it.width / 2 * zoom <= 0 && shift.y - it.height / 2 * zoom <= 0)
            assertTrue(shift.x + it.width * 1.5f * zoom >= it.width && shift.y + it.height * 1.5f * zoom >= it.height)
        }
    }
}
