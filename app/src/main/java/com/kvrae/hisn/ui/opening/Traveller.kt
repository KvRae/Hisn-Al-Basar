package com.kvrae.hisn.ui.opening

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.kvrae.hisn.ui.theme.Dawn
import kotlin.math.PI
import kotlin.math.sin

private val robe = path("M-6 -79C-13 -72 -15 -40 -17 -13Q0 -8 15 -13C13 -38 12 -62 7 -78Q0 -83 -6 -79Z")
private val cloak = path("M-5 -80C-15 -73 -20 -42 -25 -16Q-16 -12 -9 -14C-6 -38 -2 -60 4 -79Q0 -83 -5 -80Z")
private val leg = path("M-3 0H3L2.500 24H8Q9 28 7 28H-3Z")

/** The head is bowed, so the scarf falls a little forward. */
private val hood = path("M-7 -77C-10 -88 -5 -100 5 -99C12 -98 14 -91 12 -87C7 -91 4 -87 5 -79Q0 -74 -7 -77Z")
private val face = path("M5 -92C10 -93 13 -90 13 -86C13 -81 9 -79 5 -80Z")
private val lantern = path("M-4 6H4L6 10V21H-6V10ZM-4 23H4V21H-4ZM-2 6Q0 1 2 6Z")
private val flame = path("M0 11Q4 16 0 20Q-4 16 0 11Z")

private const val HIP = -28f
private const val STRIDE = 62f
private const val SWING = 20f
private const val GLOW = 78f
private val hand = Offset(22f, -58f)

/** So high is the traveller, above their feet at 0, 0. */
const val TRAVELLER_HEIGHT = 100f

/**
 * Someone on the way to the fortress who has walked [way], in their own measures, with the gaze lowered and a
 * lantern in the hand. Its light fades as [dawn] comes.
 */
fun DrawScope.traveller(way: Float, dawn: Float, colour: Color) {
    val step = sin(2 * PI * way / STRIDE).toFloat()
    val light = hand + Offset(0f, 16f)
    val glow = Brush.radialGradient(listOf(Color(0xFFFFD48F), Color.Transparent), light, GLOW)
    drawCircle(glow, GLOW, light, alpha = .6f * (1 - .8f * dawn))

    for (side in listOf(1, -1)) translate(0f, HIP) { rotate(SWING * step * side, Offset.Zero) { drawPath(leg, colour) } }
    drawPath(robe, Color(0xFF0E6469))
    drawPath(robe, colour, style = Stroke(.8f))
    drawPath(cloak, colour)
    drawPath(face, Color(0xFF8A5A44))
    drawPath(hood, Color(0xFFFFF3DC))
    drawLine(colour, Offset(3f, -72f), hand, 5f, StrokeCap.Round)
    translate(hand.x, hand.y) {
        rotate(4 * step, Offset.Zero) {
            drawPath(lantern, colour)
            drawCircle(Color(0xFFFFD48F), 4.5f, Offset(0f, 15.5f))
            drawPath(flame, Dawn)
        }
    }
}
