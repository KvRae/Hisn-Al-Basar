package com.kvrae.hisn.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.LocalNight
import com.kvrae.hisn.ui.theme.LocalTurnDay
import kotlinx.coroutines.launch

/** The panes, in the measures of lantern.xml. */
private val panes = PathParser().parsePathString("M8 88H56L62 110L52 132H12L2 110Z").toPath()
private val leading = PathParser().parsePathString("M8 88L22 110L12 132M56 88L42 110L52 132").toPath()
private const val UNITS = 64f
private const val SWING_MS = 1_800

private val Flame = Color(0xFFFFD48F)
private val Unlit = Color(0xFF25464B)
private val FromArch = 112.dp

/** A lantern on either side of the arch. They burn by night, and touching one turns day into night and back. */
@Composable
fun BoxScope.Lanterns() {
    val name = stringResource(R.string.night_mode)
    val place = Modifier.align(Alignment.TopCenter)
    Lantern(place.offset(-FromArch, 40.dp).semantics { contentDescription = name })
    // Both do the same, so a screen reader needs only one.
    Lantern(place.offset(FromArch, 40.dp).clearAndSetSemantics {})
}

@Composable
private fun Lantern(modifier: Modifier) {
    val night = LocalNight.current
    val turnDay = LocalTurnDay.current
    val body = painterResource(R.drawable.lantern)
    val light by animateFloatAsState(if (night) 1f else 0f, tween(700), label = "lantern")
    val swing = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var flame by remember { mutableStateOf(Offset.Zero) }
    Canvas(
        modifier.size(48.dp, 88.dp).onGloballyPositioned { flame = it.boundsInRoot().center }
            .toggleable(night, remember { MutableInteractionSource() }, null, role = Role.Switch) {
                scope.launch { swing.swing() }
                turnDay(flame)
            }
            .graphicsLayer {
                // It hangs from the star in the wall.
                transformOrigin = TransformOrigin(.5f, .12f)
                rotationZ = swing.value
            }
    ) {
        val picture = body.intrinsicSize
        translate((size.width - picture.width) / 2, (size.height - picture.height) / 2) { lantern(body, picture, light) }
    }
}

private suspend fun Animatable<Float, *>.swing() = animateTo(0f, keyframes {
    durationMillis = SWING_MS
    for ((i, angle) in listOf(15f, -11f, 7f, -4f, 2f).withIndex()) angle at 180 + i * 330
})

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
