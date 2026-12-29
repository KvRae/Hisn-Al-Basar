package com.kvrae.hisn.ui.common

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val LOBES = 7

/** An Andalusian arch: small arcs in a half circle, on two straight sides. */
val LobedArch = GenericShape { size, _ ->
    // The arcs swell out beyond the half circle that they stand on.
    val swell = sin(PI / LOBES / 2).toFloat()
    val radius = size.width / 2 / (1 + swell * .9f)
    val middle = Offset(size.width / 2, size.width / 2)
    fun point(i: Int) = (PI * i / LOBES).let { middle + Offset(-cos(it).toFloat(), -sin(it).toFloat()) * radius }
    // The wall between the pillars is as wide as the arcs, or the arch would look like a mushroom.
    moveTo(0f, size.height)
    lineTo(0f, point(0).y)
    lineTo(point(0).x, point(0).y)
    for (i in 0 until LOBES) {
        val centre = (point(i) + point(i + 1)) / 2f
        val turn = 180f * (i + .5f) / LOBES + 90f
        arcTo(Rect(centre, radius * swell), turn, 180f, forceMoveTo = false)
    }
    lineTo(size.width, point(LOBES).y)
    lineTo(size.width, size.height)
    close()
}

/** Battlements on the upper edge, drawn above it: what they belong to keeps its size. */
fun Modifier.battlements(color: Color) = drawWithCache {
    val step = 3.dp.toPx()
    val width = size.width / (size.width / 32.dp.toPx()).toInt().coerceAtLeast(1)
    val wall = Path().apply {
        moveTo(0f, 1f)
        var left = 0f
        while (left < size.width - 1f) {
            // Three steps up, the top, and three steps down.
            for (i in 1..3) {
                lineTo(left + width * (.08f + .1f * (i - 1)), -step * (i - 1))
                lineTo(left + width * (.08f + .1f * (i - 1)), -step * i)
            }
            for (i in 3 downTo 1) {
                lineTo(left + width * (.92f - .1f * (i - 1)), -step * i)
                lineTo(left + width * (.92f - .1f * (i - 1)), -step * (i - 1))
            }
            left += width
        }
        lineTo(size.width, 1f)
        close()
    }
    onDrawBehind { drawPath(wall, color) }
}
