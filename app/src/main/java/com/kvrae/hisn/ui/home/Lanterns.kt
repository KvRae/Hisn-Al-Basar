package com.kvrae.hisn.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.theme.Dawn

/** The panes, in the measures of lantern.xml. */
private val panes = PathParser().parsePathString("M8 88H56L62 110L52 132H12L2 110Z").toPath()
private val leading = PathParser().parsePathString("M8 88L22 110L12 132M56 88L42 110L52 132").toPath()
private const val UNITS = 64f

private val Flame = Color(0xFFFFD48F)
private val Unlit = Color(0xFF25464B)
private val FromArch = 112.dp

/** A lantern on either side of the arch: lit while the user is protected. The text beside it says the same. */
@Composable
fun Lanterns(lit: Boolean, modifier: Modifier = Modifier) {
    val body = painterResource(R.drawable.lantern)
    val light by animateFloatAsState(if (lit) 1f else 0f, tween(1_100), label = "lanterns")
    Canvas(modifier) {
        val picture = body.intrinsicSize
        for (side in listOf(-1, 1)) translate(center.x + side * FromArch.toPx() - picture.width / 2, size.height * .28f) {
            lantern(body, picture, light)
        }
    }
}

private fun DrawScope.lantern(body: Painter, picture: Size, light: Float) {
    val scale = picture.width / UNITS
    val flame = Offset(32f, 110f) * scale
    val reach = 105 * scale
    if (light > 0f) drawCircle(
        Brush.radialGradient(listOf(Flame.copy(alpha = .45f), Color.Transparent), flame, reach), reach, flame, light
    )
    drawContext.canvas.save()
    drawContext.canvas.scale(scale, scale)
    drawPath(panes, lerp(Unlit, Flame, light))
    drawPath(leading, Dawn, style = Stroke(3f))
    drawPath(panes, Dawn, style = Stroke(3f))
    drawContext.canvas.restore()
    with(body) { draw(picture) }
}
