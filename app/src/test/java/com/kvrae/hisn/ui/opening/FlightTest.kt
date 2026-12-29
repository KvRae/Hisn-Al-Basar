package com.kvrae.hisn.ui.opening

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlightTest {
    private val gate = Rect(150f, 90f, 240f, 240f)
    private val screens = listOf(Size(390f, 844f), Size(320f, 480f), Size(1280f, 800f))

    @Test
    fun `from afar the page is as it is`() = screens.forEach {
        val view = Flight(gate, it).at(0f)
        assertEquals(1f, view.zoom, .001f)
        assertEquals(0f, view.shift.getDistance(), .01f)
        assertEquals(gate.width, view.frame.width, .01f)
    }

    @Test
    fun `in the end the screen is inside the gate and full of land`() = screens.forEach {
        val view = Flight(gate, it).at(1f)
        assertTrue(view.frame.contains(Offset.Zero) && view.frame.contains(Offset(it.width - 1, it.height - 1)))
        assertEquals(1f, view.land, .001f)
        assertEquals(it.width / 2, view.landCentre.x, .01f)
        // The rounded corners of the gate are out of sight.
        assertTrue(view.frame.width * .6f >= it.width - 1)
    }

    @Test
    fun `on the way the land always fills the gate`() = screens.forEach { screen ->
        for (i in 0..50) {
            val view = Flight(gate, screen).at(i / 50f)
            // It is drawn half a screen beyond every side.
            val land = Rect(view.landCentre - Offset(screen.width, screen.height) * view.land, Size(screen.width, screen.height) * (2 * view.land))
            val seen = view.frame.intersect(Rect(Offset.Zero, screen))
            assertTrue("$screen at $i", land.left <= seen.left + 1 && land.right >= seen.right - 1)
            assertTrue("$screen at $i", land.top <= seen.top + 1 && land.bottom >= seen.bottom - 1)
        }
    }
}
