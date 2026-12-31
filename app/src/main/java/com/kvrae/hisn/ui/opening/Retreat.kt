package com.kvrae.hisn.ui.opening

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.lerp
import kotlin.math.pow

/** Before the retreat, the window is so wide and at most so high on the screen. */
private const val WIDTH = .84f
private const val HEIGHT = .62f

/** A camera that backs away from a [window] in the land until it sees all of the [screen]. */
class Retreat(private val window: Rect, private val screen: Size) {
    private val closest = minOf(screen.width * WIDTH / window.width, screen.height * HEIGHT / window.height).coerceAtLeast(1f)

    /** So many times as large is the land, seen from this [near]: 1 is before the window, 0 is far away. */
    fun zoom(near: Float) = closest.pow(near)

    /** By so much the enlarged land is moved. */
    fun shift(near: Float): Offset = lerp(window.center, screen.center, near) - window.center * zoom(near)
}
