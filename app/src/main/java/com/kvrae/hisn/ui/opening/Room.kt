package com.kvrae.hisn.ui.opening

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp

/** The window of the family, in the measures of the castle. */
val FAMILY_WINDOW = Rect(-8f, -77f, 8f, -60f)

/** The room is drawn ten times as large as the castle, with the middle of its floor at 0, 0. */
private const val ROOM_SCALE = .1f

private val opening = path("M-80 0V-95A80 75 0 0 1 80 -95V0Z")
private val lantern = path("M-5 -146H5L10 -136L6 -118H-6L-10 -136ZM-3 -118H3L0 -112Z")
private val pane = path("M-3.500 -142H3.500L6 -135L3.500 -122H-3.500L-6 -135Z")
private val sofa = path("M-74 -14V-58Q-74 -78 -56 -78H56Q74 -78 74 -58V-14Z")
private val rests = path("M-78 -12V-42Q-78 -50 -71 -50Q-64 -50 -64 -42V-12ZM78 -12V-42Q78 -50 71 -50Q64 -50 64 -42V-12Z")
private val ground = Rect(-80f, -170f, 80f, 0f)

/** The room behind [FAMILY_WINDOW] where the [family] is at home on this [evening]. The [frame] is of the castle's stone. */
fun DrawScope.familyRoom(evening: Evening, frame: Color) = withTransform({
    translate(FAMILY_WINDOW.center.x, FAMILY_WINDOW.bottom)
    scale(ROOM_SCALE, ROOM_SCALE, Offset.Zero)
}) {
    clipPath(opening) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF7B27C), Color(0xFFFFD9A0)), ground.top, ground.bottom), ground.topLeft, ground.size)
        for (x in listOf(-48f, 48f)) star(Offset(x, -108f), 8f, Color(0xFFEFA06E))
        val lamp = Offset(0f, -128f)
        drawCircle(Brush.radialGradient(listOf(Color(0xF2FFF3DC), Color(0x00FFF3DC)), lamp, 52f), 52f, lamp, alpha = 1 - .8f * evening.dark)
        drawLine(Color(0xFF4A2430), Offset(0f, -170f), Offset(0f, -146f), 1.5f)
        drawPath(lantern, Color(0xFFA2482F))
        drawPath(pane, lerp(Color(0xFFFFF3DC), Color(0xFFB07A58), evening.dark))

        drawRect(Color(0xFFA2482F), Offset(-80f, -14f), Size(160f, 14f))
        drawLine(Color(0xFFFFB48F), Offset(-80f, -9f), Offset(80f, -9f), 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))
        drawPath(sofa, Color(0xFF1B5A5F))
        drawPath(rests, Color(0xFF0E6469))
        drawRect(Color(0xFF23696D), Offset(-74f, -30f), Size(148f, 18f))
        dusk(evening)
        family(evening)
        shadows(evening)
        ring(evening)
    }
    drawPath(opening, frame, style = Stroke(7f))
    drawRect(frame, Offset(-90f, 0f), Size(180f, 9f))
}
