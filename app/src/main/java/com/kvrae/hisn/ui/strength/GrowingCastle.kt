package com.kvrae.hisn.ui.strength

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import com.kvrae.hisn.ui.opening.path
import com.kvrae.hisn.ui.theme.Dawn

private const val WIDTH = 136f
private const val HEIGHT = 124f

/** Where the towers stand, on both sides of the keep. */
private const val OUTER = 47f
private const val INNER = 26f

private val Dark = Color(0xFF3A1D28)
private val Light = Color(0xFFFFE0A0)
private val Pole = Color(0xFFFFF3DC)

/** From its left corner, with the top at 0, for a keep 20 wide. */
private val crack = path("M15.5 0l-3 7l3.5 5l-3 7")
private val window = path("M-2.6 0v-5a2.6 2.6 0 0 1 5.2 0v5z")
private val gate = path("M-7.5 0v-12.500a7.5 7.5 0 0 1 15 0v12.500z")
private val bars = path("M-2.6 0v-20M2.6 0v-20M-7.5 -6h15M-7.5 -12.500h15")
private val flag = path("M0 -18q7 -4 15 1q-6 2 -6 5q-5 -1 -9 2z")

/**
 * A small, cracked tower at 0 and a strong castle at 1. On the way, the wall, the towers and the flags are added one
 * after the other. [strength] is read while drawing, so nothing is composed again while it grows. The words beside it
 * say the same, so screen readers skip it.
 */
@Composable
fun GrowingCastle(strength: () -> Float, modifier: Modifier = Modifier) = Canvas(modifier) {
    val scale = minOf(size.width / WIDTH, size.height / HEIGHT)
    withTransform({
        translate(size.width / 2, size.height - 7 * scale)
        scale(scale, scale, Offset.Zero)
    }) { growingCastle(strength()) }
}

/** The stone of the walls and its lighter rim. It is grey at first, and warm once the castle is strong. */
private class Stone(weak: Long, strong: Long, weakRim: Long, strongRim: Long, warmth: Float) {
    val wall = lerp(Color(weak), Color(strong), warmth)
    val rim = lerp(Color(weakRim), Color(strongRim), warmth)
}

private fun DrawScope.growingCastle(strength: Float) {
    /** How much of a part stands that is built between [from] and [to]. A little more than 1 while it springs up. */
    fun built(from: Float, to: Float) = ((strength - from) / (to - from)).coerceIn(0f, 1.1f)
    val warmth = built(.1f, .72f).coerceAtMost(1f)
    val front = Stone(0xFF6E8083, 0xFFC4705C, 0xFF83969A, 0xFFDD8C70, warmth)
    val back = Stone(0xFF5C6E71, 0xFF9A4C4A, 0xFF6E8083, 0xFFB7625A, warmth)
    val keep = lerp(28f, 88f, strength)
    val inner = 68 * built(.55f, .7f)
    val outer = 54 * built(.36f, .5f)

    glow(strength.coerceIn(0f, 1f), built(.84f, 1f))
    flag(0f, keep, built(.72f, .83f))
    for (side in listOf(-1, 1)) {
        flag(side * OUTER, outer, built(.84f, 1f) * .8f)
        tower(side * INNER, inner, 15f, 2, back)
        window(side * INNER, inner - 18, built(.62f, .7f))
    }
    keep(keep, strength, built(.1f, .16f), built(.5f, .6f), back)
    tower(0f, 30 * built(.18f, .32f), 84f, 9, front)
    for (side in listOf(-1, 1)) {
        tower(side * OUTER, outer, 20f, 3, front)
        window(side * OUTER, outer - 20, built(.42f, .5f))
    }
    gate(strength, built(.84f, 1f), front.wall)
    val ground = lerp(26f, 66f, built(0f, .4f))
    drawOval(lerp(Color(0xFF4A5C5E), Color(0xFFE9B48A), warmth), Offset(-ground, -3.5f), Size(2 * ground, 9f))
}

/** Soft light without an edge. It grows with the castle, and is brightest once the castle is [finished]. */
private fun DrawScope.glow(light: Float, finished: Float) {
    val middle = Offset(0f, -58f)
    val radius = 62f + 12f * finished
    val bright = Dawn.copy(alpha = .45f * light + .2f * finished)
    // Fades slowly at the rim, so that no circle can be seen.
    fun faded(part: Float) = bright.copy(alpha = bright.alpha * part)
    val colors = arrayOf(0f to bright, .45f to faded(.5f), .75f to faded(.14f), 1f to faded(0f))
    drawCircle(Brush.radialGradient(*colors, center = middle, radius = radius), radius, middle)
}

private fun DrawScope.keep(height: Float, strength: Float, light: Float, second: Float, stone: Stone) {
    val width = lerp(20f, 34f, strength)
    tower(0f, height, width, if (second > 0f) 4 else 3, stone)
    val broken = 1 - ((strength - .15f) / .3f).coerceIn(0f, 1f)
    if (broken > 0f) withTransform({ translate(-width / 2, -height) }) {
        drawPath(crack, Dark, alpha = .8f * broken, style = Stroke(1.2f))
    }
    window(-width * .2f, height - 19, light)
    if (second > 0f) window(width * .2f, height - 19, second)
}

/** Stands on the ground, [height] high, with a rim and [teeth] battlements. */
private fun DrawScope.tower(x: Float, height: Float, width: Float, teeth: Int, stone: Stone) {
    if (height < 6f) return
    val rim = (width * .1f + .8f).coerceAtMost(3f)
    val left = x - width / 2
    drawRect(stone.wall, Offset(left, -height), Size(width, height))
    drawRect(stone.rim, Offset(left - rim, -height), Size(width + 2 * rim, 4.5f))
    val tooth = (width + 2 * rim) / (2 * teeth - 1)
    repeat(teeth) { drawRect(stone.rim, Offset(left - rim + 2 * it * tooth, -height - 4.5f), Size(tooth, 5f)) }
}

private fun DrawScope.window(x: Float, height: Float, light: Float) {
    if (height < 8f) return
    withTransform({ translate(x, -height) }) { drawPath(window, lerp(Dark, Light, light.coerceAtMost(1f))) }
}

/** A bare door at first, then a gate with bars, and light behind it in the end. */
private fun DrawScope.gate(strength: Float, light: Float, stone: Color) {
    val size = lerp(.45f, 1f, strength)
    withTransform({ scale(size, size, Offset.Zero) }) {
        drawPath(gate, lerp(Dark, Light, light.coerceAtMost(1f)))
        if (strength > .3f) drawPath(bars, stone, style = Stroke(1.2f))
    }
}

private fun DrawScope.flag(x: Float, height: Float, size: Float) {
    if (size <= 0f) return
    withTransform({
        translate(x, -height - 4)
        scale(size, size, Offset.Zero)
    }) {
        drawLine(Pole, Offset.Zero, Offset(0f, -18f), 1.5f)
        drawPath(flag, Dawn)
    }
}
