package com.kvrae.hisn.ui.opening

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.kvrae.hisn.ui.theme.Dawn
import kotlin.math.PI
import kotlin.math.sin

private val Skin = Color(0xFFC98E6B)
private val Ink = Color(0xFF4A2430)
private val Cream = Color(0xFFFFF3DC)
private val Glow = Color(0xFFC8FFF0)

private val body = path("M-21 2C-24 -30 -17 -45 0 -45C17 -45 24 -30 21 2Z")
private val lap = path("M-22 -4Q0 -12 22 -4L25 20Q0 27 -25 20Z")

/** Smiling, with the gaze lowered. */
private val face = path("M-5.500 -58Q-3.500 -56 -1.500 -58M1.500 -58Q3.500 -56 5.500 -58M-3 -52.500Q0 -49.500 3 -52.500")
private val beard = path(
    "M-10.500 -57C-11 -46 -6 -43 0 -43C6 -43 11 -46 10.500 -57Q8 -54.500 4.500 -54.500Q0 -56 -4.500 -54.500Q-8 -54.500 -10.500 -57Z"
)
private val smile = path("M-4 -52.500Q0 -47.500 4 -52.500Q0 -54 -4 -52.500Z")
private val cap = path("M-11 -61Q-10 -71 0 -71Q10 -71 11 -61Q0 -65 -11 -61Z")
private val hair = path("M-11 -56Q-13 -71 0 -71Q13 -71 11 -56Q8 -63 1 -63Q-7 -62 -11 -56Z")
private val scarf = path("M-15 -39C-18 -60 -13 -72 0 -72C13 -72 18 -60 15 -39Q0 -31 -15 -39Z")

/** Parents and two children on a sofa whose seat is at y -32, happy with their screens. [time] in seconds moves them. */
fun DrawScope.family(time: Float) {
    val father = Color(0xFF0F4A50)
    person(Offset(-43f, -32f), 1.02f, 4f + sway(time, 5f, 0f), father, Color(0xFF0A3A40)) {
        head()
        drawPath(beard, Ink)
        drawPath(smile, Skin)
        drawPath(cap, Cream)
        arm(father, -1, Offset(-9f, -13f))
        arm(father, 1, Offset(30f, -22f))
    }
    val mother = Color(0xFF7A3B4A)
    person(Offset(43f, -32f), 1f, -4f + sway(time, 5f, 2f), mother, Color(0xFF642E3C)) {
        veiled(Cream)
        device(Size(13f, 17f), time) {
            arm(mother, -1, Offset(-8f, -15f))
            arm(mother, 1, Offset(8f, -15f))
        }
    }
    val girl = Color(0xFFE98D74)
    val hop = -1.500f * (1 + sway(time, 1.1f, 0f) / SWAY)
    person(Offset(13f, -26f + hop), .7f, 3f, girl, Color(0xFFC96C55)) {
        veiled(Color(0xFFFFD48F))
        arm(girl, 1, Offset(24f + sway(time, .8f, 1f), -48f))
        arm(girl, -1, Offset(-20f, -18f))
    }
    person(Offset(-13f, -26f), .72f, -2f + sway(time, 3f, 1f), Cream, Color(0xFF3F7F83)) {
        head()
        drawPath(hair, Ink)
        device(Size(30f, 20f), time + 1) {
            arm(Cream, -1, Offset(-13f, -15f))
            arm(Cream, 1, Offset(13f, -15f))
        }
    }
}

private const val SWAY = 1.5f

private fun sway(time: Float, period: Float, start: Float) = SWAY * sin(2 * PI * (time + start) / period).toFloat()

/** Somebody who sits at [seat] and leans by [lean] degrees. [rest] draws the head and the arms. */
private fun DrawScope.person(
    seat: Offset, scale: Float, lean: Float, robe: Color, knees: Color, rest: DrawScope.() -> Unit,
) = withTransform({
    translate(seat.x, seat.y)
    rotate(lean, Offset.Zero)
    scale(scale, scale, Offset.Zero)
}) {
    drawPath(body, robe)
    drawPath(lap, knees)
    rest()
    drawPath(face, Ink, style = Stroke(1.1f, cap = StrokeCap.Round))
}

private fun DrawScope.head() = drawCircle(Skin, 10.5f, Offset(0f, -57f))

private fun DrawScope.veiled(colour: Color) {
    drawPath(scarf, colour)
    drawOval(Skin, Offset(-8.5f, -66f), Size(17f, 19f))
}

/** The arm on the left ([side] is -1) or right, down to the [hand]. */
private fun DrawScope.arm(sleeve: Color, side: Int, hand: Offset) {
    drawLine(sleeve, Offset(17f * side, -31f), hand, 8f, StrokeCap.Round)
    drawCircle(Skin, 3.6f, hand)
}

/** A screen seen from behind, with the star of Hisn on it. Its light falls on whoever holds it with these [hands]. */
private fun DrawScope.device(size: Size, time: Float, hands: DrawScope.() -> Unit) {
    val light = Offset(0f, -26f)
    drawCircle(Brush.radialGradient(listOf(Glow, Color.Transparent), light, 26f), 26f, light, alpha = .5f + .06f * sway(time, 1.7f, 0f))
    hands()
    val corner = Offset(-size.width / 2, -13 - size.height)
    drawRoundRect(Color(0xFF14363A), corner, size, CornerRadius(2f))
    drawLine(Color(0xFFD9FFF6), corner + Offset(2f, 0f), corner + Offset(size.width - 2, 0f), 1.6f)
    star(Offset(0f, -13 - size.height / 2), 2.3f, Dawn)
}

/** Two squares, one of them turned. */
internal fun DrawScope.star(centre: Offset, half: Float, colour: Color) {
    val corner = centre - Offset(half, half)
    drawRect(colour, corner, Size(2 * half, 2 * half))
    rotate(45f, centre) { drawRect(colour, corner, Size(2 * half, 2 * half)) }
}
