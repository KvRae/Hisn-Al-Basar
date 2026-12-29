package com.kvrae.hisn.ui.people

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.kvrae.hisn.blocking.BlurPatch
import com.kvrae.hisn.domain.detection.BlurRule
import com.kvrae.hisn.domain.detection.BlurStrength
import com.kvrae.hisn.domain.detection.Box
import com.kvrae.hisn.domain.detection.Person

private const val WIDTH = 300
private const val HEIGHT = 300

/** Where the drawn person is in the picture. */
private const val LEFT = 65f
private const val TOP = 75f
private const val ENLARGED = 1.2f
private val someone = Person(
    Box(1f, LEFT + 16 * ENLARGED, TOP + 20 * ENLARGED, LEFT + 124 * ENLARGED, TOP + 150 * ENLARGED), woman = null
)

/** A drawn picture with someone in it, covered exactly as on the screen. */
@Composable
fun BlurExample(woman: Boolean, rule: BlurRule, strength: BlurStrength, modifier: Modifier = Modifier) {
    val picture = remember(woman) { pictureOf(woman) }
    val patch = remember(picture, rule.wide, strength) {
        rule.areaOf(someone).regionIn(WIDTH, HEIGHT)?.let { BlurPatch.of(picture.asAndroidBitmap(), it, strength) }
    }
    Canvas(modifier.aspectRatio(WIDTH / HEIGHT.toFloat()).clip(MaterialTheme.shapes.large)) {
        scale(size.width / WIDTH, size.height / HEIGHT, Offset.Zero) {
            drawImage(picture)
            val area = patch?.region ?: return@scale
            val topLeft = IntOffset(area.left, area.top)
            val space = IntSize(area.right - area.left, area.bottom - area.top)
            val corner = CornerRadius(minOf(space.width, space.height) / 10f)
            val shape = Path().apply {
                addRoundRect(
                    RoundRect(area.left.toFloat(), area.top.toFloat(), area.right.toFloat(), area.bottom.toFloat(), corner)
                )
            }
            clipPath(shape) { drawImage(patch.tiny.asImageBitmap(), dstOffset = topLeft, dstSize = space) }
        }
    }
}

private fun pictureOf(woman: Boolean) = ImageBitmap(WIDTH, HEIGHT).also { picture ->
    val whole = Size(WIDTH.toFloat(), HEIGHT.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(picture), whole) {
        drawRect(Color(0xFFBFDDEB))
        drawCircle(Color(0xFFF6D37A), 26f, Offset(250f, 48f))
        drawCircle(Color(0xFF8DB88A), 130f, Offset(40f, 300f))
        drawCircle(Color(0xFF6FA37A), 120f, Offset(270f, 320f))
        translate(LEFT, TOP) { scale(ENLARGED, ENLARGED, Offset.Zero) { drawSomeone(woman) } }
    }
}
