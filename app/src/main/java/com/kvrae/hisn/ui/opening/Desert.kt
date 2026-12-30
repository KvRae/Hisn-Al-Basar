package com.kvrae.hisn.ui.opening

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.kvrae.hisn.ui.common.NightLand
import com.kvrae.hisn.ui.common.crescent
import com.kvrae.hisn.ui.theme.DeepLight

private val Light = Color(0xFFFFF3DC)
private val Glow = Color(0xFFFFB48F)

/** Where the stars are, in parts of the width and of the height. All of them are above the verse. */
private val stars = listOf(
    .08f to .055f, .19f to .10f, .31f to .045f, .42f to .095f, .56f to .06f, .67f to .11f, .78f to .05f, .9f to .09f, .96f to .04f
)
private val palm = path(
    "M-2 0Q-1 -44 3 -80L6 -80Q5 -40 4 0ZM5 -80Q-16 -100 -34 -78Q-14 -90 5 -80Q-20 -86 -26 -58Q-12 -80 5 -80" +
        "Q-4 -108 -22 -106Q-4 -98 5 -80Q12 -108 32 -106Q12 -98 5 -80Q26 -100 44 -78Q24 -90 5 -80Q30 -86 36 -58Q22 -80 5 -80Z"
)

/**
 * The land behind the gate, for a screen of this size: the desert before sunrise ([rising] is 0) until the sun is up
 * (1), or by [night] the moon, with the castle on the horizon and a traveller who has come [way] of the way across.
 *
 * The verse stands in the upper part, down to [sky]. Up to there is nothing but sky, except for the sun, which
 * only rises when the verse is gone. The sides reach over the edge, for a camera that isn't in the middle.
 *
 * The camera is [near] the window of the family in the castle (1) or sees everything (0). Then the [dome] has closed.
 */
fun DrawScope.desert(sky: Float, rising: Float, way: Float, night: Boolean, near: Float, dome: Float) {
    if (near <= 0f) return land(sky, rising, way, night, dome)
    val castle = castlePlace(sky)
    val window = Rect(castle.gate + FAMILY_WINDOW.topLeft * castle.scale, FAMILY_WINDOW.size * castle.scale)
    val camera = Retreat(window, size)
    val shift = camera.shift(near)
    withTransform({
        translate(shift.x, shift.y)
        scale(camera.zoom(near), camera.zoom(near), Offset.Zero)
    }) { land(sky, rising, way, night, dome) }
}

private class CastlePlace(val gate: Offset, val scale: Float)

/** As in the picture of the arch, into which the camera backs out in the end. */
private fun DrawScope.castlePlace(sky: Float): CastlePlace {
    val land = size.height * (1 - sky)
    val scale = minOf(land * .35f / CASTLE_HEIGHT, size.width / 360f * 1.2f)
    return CastlePlace(Offset(size.width * .78f, size.height * sky + land * .36f), scale)
}

private fun DrawScope.land(sky: Float, rising: Float, way: Float, night: Boolean, dome: Float) {
    val dawn = if (night) 0f else rising
    val w = size.width
    val h = size.height
    val land = h * (1 - sky)
    fun low(part: Float) = h * sky + land * part
    val measure = minOf(land / 368f, w / 360f)

    drawRect(
        Brush.verticalGradient(
            0f to lerp(NightLand.sky[0], Color(0xFFF7A58A), dawn),
            sky * .75f to lerp(NightLand.sky[1], Color(0xFFFBBE98), dawn),
            sky to lerp(NightLand.sky[2], Color(0xFFFFD0A2), dawn),
            sky + (1 - sky) * .35f to lerp(NightLand.sky[3], Color(0xFFFFD7A6), dawn),
            startY = 0f, endY = h
        ),
        Offset(-w / 2, -h / 2), Size(w * 2, h * 2)
    )
    if (dawn < 1f) for ((i, star) in stars.withIndex()) drawCircle(
        Light, (if (i % 3 == 0) 1.7f else 1.1f) * measure, Offset(star.first * w, star.second * h), alpha = .85f * (1 - dawn)
    )

    val sun = Offset(w * .5f, low(.52f - .62f * dawn))
    val reach = land * .55f
    drawCircle(Brush.radialGradient(listOf(Glow.copy(alpha = .65f), Color.Transparent), sun, reach), reach, sun)
    if (dawn > 0f) drawCircle(Light, 44 * measure, sun)
    if (night && rising > 0f) crescent(Offset(sun.x, low(.52f - .82f * rising)), 28 * measure)

    val place = castlePlace(sky)
    val castle = place.gate
    at(castle, place.scale) {
        castle(dawn, way * WALK_MS / 1000)
        dome(dome, 1 - rising)
    }
    hill(w, h, low(.36f), low(.30f), low(.37f), lerp(NightLand.far, Color(0xFFE98D74), dawn))
    road(castle, low(.56f), measure, lerp(NightLand.road, Color(0xFFFFD9B0), dawn))
    hill(w, h, low(.50f), low(.60f), low(.50f), lerp(NightLand.near, Color(0xFFD27A68), dawn))
    val tree = lerp(NightLand.palm, DeepLight, dawn)
    at(Offset(w * .13f, low(.66f)), 1.25f * measure) { drawPath(palm, tree) }
    at(Offset(w * .24f, low(.67f)), .85f * measure) { drawPath(palm, tree) }

    val measured = land * .25f / TRAVELLER_HEIGHT
    val from = -.2f * w
    val distance = way * .62f * w
    at(Offset(from + distance, low(.795f)), measured) {
        traveller(distance / measured, dawn, lerp(Color(0xFF20161F), Color(0xFF4A2430), dawn))
    }
    hill(w, h, low(.80f), low(.75f), low(.84f), lerp(Color(0xFF3A2430), Color(0xFFB8655F), dawn))
}

private fun DrawScope.at(place: Offset, scale: Float, draw: DrawScope.() -> Unit) = withTransform({
    translate(place.x, place.y)
    scale(scale, scale, Offset.Zero)
}) { draw() }

/** A dune from its height on the [left] over the [middle] to the [right]. */
private fun DrawScope.hill(w: Float, h: Float, left: Float, middle: Float, right: Float, colour: Color) = drawPath(
    Path().apply {
        moveTo(-w / 2, left)
        cubicTo(0f, left, w * .2f, middle, w * .5f, middle)
        cubicTo(w * .8f, middle, w, right, w * 1.5f, right)
        lineTo(w * 1.5f, h * 1.5f)
        lineTo(-w / 2, h * 1.5f)
        close()
    }, colour
)

/** From the gate of the castle down to the next dune. */
private fun DrawScope.road(gate: Offset, end: Float, measure: Float, colour: Color) = drawPath(
    Path().apply {
        val drop = end - gate.y
        moveTo(gate.x - 6 * measure, gate.y)
        cubicTo(gate.x - 4 * measure, gate.y + drop * .5f, gate.x - 70 * measure, gate.y + drop * .4f, gate.x - 60 * measure, end + drop * .4f)
        lineTo(gate.x - 24 * measure, end + drop * .4f)
        cubicTo(gate.x - 40 * measure, gate.y + drop * .5f, gate.x + 12 * measure, gate.y + drop * .5f, gate.x + 6 * measure, gate.y)
        close()
    }, colour
)
