package com.kvrae.hisn.ui.people

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.ui.theme.Mist

private fun path(data: String) = PathParser().parsePathString(data).toPath()
private val scarf = path("M34 72c0-34 14-52 36-52s36 18 36 52c0 22 8 34 8 46H26c0-12 8-24 8-46z")
private val shortHair = path("M44 60c-2-26 10-38 26-38s28 12 26 38z")
private val shoulders = path("M16 150c2-34 24-46 54-46s52 12 54 46z")
private val neck = path("M60 86h20v22c-4 7-16 7-20 0z")
private val fringe = path("M47 62c0-22 8-28 23-28s23 6 23 28c-8-11-38-11-46 0z")
private val skin = Color(0xFFE0A681)

/** A drawn stand-in for a picture on the screen. */
@Composable
fun Portrait(woman: Boolean, blurred: Boolean, modifier: Modifier = Modifier) {
    val radius by animateDpAsState(if (blurred) 14.dp else 0.dp)
    Canvas(
        modifier.aspectRatio(14 / 15f).clip(MaterialTheme.shapes.large)
            .blur(radius)
    ) {
        drawRect(if (woman) Color(0xFFF3D9C4) else Mist)
        scale(size.width / PORTRAIT.width, size.height / PORTRAIT.height, Offset.Zero) { drawSomeone(woman) }
    }
}

val PORTRAIT = Size(140f, 150f)

/** Fills an area as large as [PORTRAIT]. */
fun DrawScope.drawSomeone(woman: Boolean) {
    if (woman) drawPath(scarf, Color(0xFFC4576A)) else drawPath(shortHair, Color(0xFF2B2B33))
    drawPath(shoulders, if (woman) Color(0xFFA94559) else Color(0xFF3F6F8F))
    if (!woman) drawPath(neck, Color(0xFFCB8F6C))
    drawOval(skin, Offset(if (woman) 50f else 49f, 40f), Size(if (woman) 40f else 42f, 52f))
    if (!woman) drawPath(fringe, Color(0xFF2B2B33))
}
