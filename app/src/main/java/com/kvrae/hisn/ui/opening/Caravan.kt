package com.kvrae.hisn.ui.opening

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.kvrae.hisn.ui.theme.Dawn
import kotlin.math.PI
import kotlin.math.sin

private val body = path(
    "M-32 -44C-34 -54 -25 -58 -18 -60C-12 -62 -9 -75 -2 -75C5 -75 8 -63 15 -58C21 -54 26 -54 29 -60C32 -67 32 -77 37 -82" +
        "L37 -86L41 -83C44 -83 46 -82 48 -81L57 -77C60 -76 60 -72 57 -71L48 -71C44 -70 43 -64 41 -57C38 -46 31 -38 20 -36" +
        "C8 -33 -12 -33 -22 -35C-28 -36 -31 -39 -32 -44Z"
)
private val leg = path("M-4.500 0H4.500C4 14 2.200 20 2.200 25L1.700 41L4.500 45H-3L-1.700 41L-2 25C-2.200 20 -4 14 -4.500 0Z")
private val blanket = path("M-15 -61C-10 -64 -8 -76 -2 -76C5 -76 7 -65 12 -61L11 -41H-15Z")
private val rider = path("M-12 -62C-12 -78 -9 -92 -2 -93C5 -92 8 -79 10 -66L12 -52H4L0 -64Z")
private val scarf = path("M4.500 -100C3 -106 -6 -107 -8 -100C-10 -95 -14 -91 -18 -89C-11 -87 -6 -90 -4 -94C-3 -98 0 -100 4.500 -100Z")

/** Where a leg begins, and whether it steps with the first or the second pair. */
private val legs = listOf(-19f to 1, 20f to -1, -25f to -1, 14f to 1)
private const val HIP = -44f
private const val STRIDE = 46f
private const val SWING = 13f

/** So high are a camel and its rider, above their feet at 0, 0. */
const val RIDER_HEIGHT = 107f

/** A bedouin on a camel that has walked [way], in its own measures. */
fun DrawScope.riderOnCamel(way: Float, colour: Color) {
    val step = sin(2 * PI * way / STRIDE).toFloat()
    for ((x, pair) in legs) translate(x, HIP) { rotate(SWING * step * pair, Offset.Zero) { drawPath(leg, colour) } }
    drawPath(body, colour)
    drawPath(blanket, Dawn)
    drawLine(colour, Offset(-15f, -47f), Offset(11f, -47f), 1.6f)
    drawPath(rider, Color(0xFF0E6469))
    drawPath(rider, colour, style = Stroke(.8f))
    drawCircle(colour, 5f, Offset(-1.5f, -98f))
    drawPath(scarf, Color(0xFFFFF3DC))
}
