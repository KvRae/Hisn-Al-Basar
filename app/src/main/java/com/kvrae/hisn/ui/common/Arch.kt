package com.kvrae.hisn.ui.common


import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.onPlaced
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.DeepLight
import com.kvrae.hisn.ui.theme.LocalNight

private const val WIDTH = 200f
private const val HEIGHT = 232f

private fun path(data: String) = PathParser().parsePathString(data).toPath()
private val frame = path("M20 232V104C20 50 56 14 100 6C144 14 180 50 180 104V232Z")
private val frameLight = path("M20 232V104C20 50 56 14 100 6V24C66 32 36 62 36 108V232Z")
val doorway = path("M36 232V108C36 62 66 32 100 24C134 32 164 62 164 108V232Z")
private val farHills = path("M20 166c26-22 48-22 74-4s60 12 92-10v80H20z")
private val nearHills = path("M20 190c34-20 66-10 92-2s44-4 68-14v60H20z")
private val castle = path(
    "M116 172V146h2v-3h2v3h2v-3h2v3h2v8h4V140h2v-3h2v3h3v-3h2v3h3v-3h2v3h2v14h4v-8h2v-3h2v3h2v-3h2v3h2v26z"
)
private val castleLights = path("M136 172v-7a3 4 0 0 1 6 0v7zM138 150v-3a1.500 2 0 0 1 3 0v3zM120 156v-3a1.500 2 0 0 1 3 0v3zM155 156v-3a1.500 2 0 0 1 3 0v3z")
private val palm = path(
    "M57 198Q58 176 61 158L63 158Q61 178 60 198ZM62 158Q52 148 44 158Q53 152 62 158Q50 154 48 168Q54 157 62 158" +
        "Q58 144 50 146Q58 149 62 158Q66 144 74 146Q66 149 62 158Q72 148 80 158Q71 152 62 158Q74 154 76 168Q70 157 62 158Z"
)
private val road =
    path("M62 240c4-22 52-22 48-36-3-9-20-8-14-18 1 8 34 6 36 22 2 14-22 16-24 32z")
private val panels = path("M50 116c0-26 16-46 36-54v72H50zM50 150h36v66H50z")
private val sky = Brush.verticalGradient(listOf(Color(0xFFF7A58A), Color(0xFFFFD7A6)), 24f, 150f)
private val nightSky = Brush.verticalGradient(NightLand.sky, 24f, 178f)
private val stars = listOf(Offset(66f, 74f), Offset(84f, 52f), Offset(118f, 48f), Offset(136f, 78f), Offset(58f, 104f), Offset(146f, 108f))

/**
 * The view from inside the fort: the doors stand open to a calm morning while the user is protected
 * ([open] is 1), and are shut while they are not (0). The picture repeats what the text beside it
 * says, so screen readers skip it. [from] is where the doors start to move.
 */
@Composable
fun Arch(open: Float, modifier: Modifier = Modifier, from: Float = 0f) {
    val gates = LocalGates.current
    val night = LocalNight.current
    val opened = remember { Animatable(if (gates != null) 1f else from) }
    LaunchedEffect(open) {
        gates?.arrived()
        opened.animateTo(open, tween(1_100))
    }
    // Kept as a picture: cutting out the shapes again for every frame made scrolling stutter.
    val reported = if (gates == null) modifier else modifier.onPlaced(gates::report)
    Canvas(reported.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val place = pictureIn(Rect(Offset.Zero, size))
        withTransform({
            translate(place.left, place.top)
            scale(place.width / WIDTH, place.width / WIDTH, Offset.Zero)
        }) { arch(opened.value, night) }
    }
}

/** The picture keeps its shape and stands on the ground of its [space]. */
private fun pictureIn(space: Rect): Rect {
    val scale = minOf(space.width / WIDTH, space.height / HEIGHT)
    return Rect(
        Offset(space.center.x - WIDTH * scale / 2, space.bottom - HEIGHT * scale), Size(WIDTH * scale, HEIGHT * scale)
    )
}

/** Where the [doorway] of an arch is that fills this [space]. */
fun doorwayIn(space: Rect): Rect {
    val picture = pictureIn(space)
    val scale = picture.width / WIDTH
    val opening = doorway.getBounds()
    return Rect(picture.topLeft + opening.topLeft * scale, opening.size * scale)
}

private fun DrawScope.arch(open: Float, night: Boolean) {
    drawPath(frame, DeepLight)
    drawPath(frameLight, Color.White, alpha = .12f)
    clipPath(doorway) {
        drawRect(if (night) nightSky else sky, size = Size(WIDTH, HEIGHT))
        val light = Offset(100f, 126f + 60f * (1 - open))
        if (night) {
            for (star in stars) drawCircle(NightLand.moon, 1.1f, star, alpha = .85f)
            crescent(light - Offset(0f, 34f), 17f)
        } else drawCircle(Color(0xFFFFF3DC), 27f, light)
        drawPath(castle, if (night) NightLand.castle else Color(0xFF6D3540))
        drawPath(castleLights, Color(0xFFFFD48F))
        drawPath(farHills, if (night) NightLand.far else Color(0xFFE98D74))
        drawPath(nearHills, if (night) NightLand.near else Color(0xFFB8655F))
        drawPath(road, if (night) NightLand.road else Color(0xFFFFD9B0))
        drawPath(palm, if (night) NightLand.palm else DeepLight)
        drawRect(Color(0xFF0B2226), size = Size(WIDTH, HEIGHT), alpha = .6f * (1 - open))
    }
    if (open < 1f) {
        door(open)
        withTransform({ scale(-1f, 1f, Offset(WIDTH / 2, 0f)) }) { door(open) }
    }
}

/** The left door. It gets narrower as it turns on its hinge. */
private fun DrawScope.door(open: Float) =
    withTransform({ scale(1 - open, 1f, Offset(36f, 0f)) }) {
        clipPath(doorway) {
            drawRect(Color(0xFF25464B), Offset(36f, 0f), Size(64f, HEIGHT))
            drawPath(panels, Color(0xFF3B646A), style = Stroke(3f))
            drawLine(Color(0xFF0B2226), Offset(99.5f, 0f), Offset(99.5f, HEIGHT), 1.5f)
            drawCircle(Dawn, 3.5f, Offset(91f, 142f))
        }
    }
