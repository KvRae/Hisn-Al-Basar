package com.kvrae.hisn.ui.opening

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.lerp
import kotlin.math.pow

/** This part of a gate is open to all sides: its upper corners are rounded. */
private const val OPEN_WIDTH = .6f
private const val OPEN_HEIGHT = .84f

/** A camera flying towards a [gate] on the [screen], until it sees nothing but what lies behind the gate. */
class Flight(private val gate: Rect, private val screen: Size) {
    private val focus = Offset(gate.center.x, gate.bottom - gate.height * OPEN_HEIGHT / 2)
    private val closest = maxOf(
        screen.width / (gate.width * OPEN_WIDTH), screen.height / (gate.height * OPEN_HEIGHT), 1f
    )

    /** What the camera shows when it is [near]: 0 is the whole page, 1 is inside the gate. */
    fun at(near: Float): View {
        // Every moment comes closer by the same factor. In equal steps the end would seem to stand still.
        val zoom = closest.pow(near)
        val shift = lerp(focus, screen.center, near) - focus * zoom
        val frame = Rect(gate.topLeft * zoom + shift, gate.size * zoom)
        // The land behind fills the gate, but is never larger than the screen.
        val land = maxOf(frame.width / screen.width, frame.height / screen.height).coerceAtMost(1f)
        return View(zoom, shift, frame, land, lerp(frame.center, screen.center, near))
    }

    /**
     * The page is drawn [zoom] times as large and moved by [shift], which puts the gate at [frame]. The land
     * behind it is [land] times as large as the screen, with its middle at [landCentre].
     */
    data class View(val zoom: Float, val shift: Offset, val frame: Rect, val land: Float, val landCentre: Offset)
}
