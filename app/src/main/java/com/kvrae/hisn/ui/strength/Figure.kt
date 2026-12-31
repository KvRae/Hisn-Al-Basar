package com.kvrae.hisn.ui.strength

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import com.kvrae.hisn.ui.opening.path
import com.kvrae.hisn.ui.opening.star
import com.kvrae.hisn.ui.theme.Dawn

private const val WIDTH = 120f
private const val HEIGHT = 150f
private const val HIP = -62f
private const val SHOULDER = -103f

private val Skin = Color(0xFFC98E6B)
private val Hair = Color(0xFF4A2430)
private val Dull = Color(0xFF7B9093)
private val Bright = Color(0xFF1F9096)
private val Cream = Color(0xFFFFF3DC)

/** Around the middle of the head. */
private val hair = path(
    "M-11.6 -1C-13 -12 -7 -14 0 -14C7 -14 13 -12 11.6 -1C11 -5 8.5 -7.5 4 -7.5Q-3 -7.5 -7 -8.5Q-10.5 -5.5 -11.6 -1Z"
)
private val beard = path(
    "M-11.5 0C-11.5 10 -6 14.5 0 14.5C6 14.5 11.5 10 11.5 0C10 5 8 8.5 4.5 9.2Q0 10 -4.5 9.2C-8 8.5 -10 5 -11.5 0Z"
)

/**
 * A man who stands thin and stooped at 0, and upright, broad and cheerful at 1. [strength] is read while drawing, so
 * nothing is composed again while he grows. The words beside him say the same, so screen readers skip him.
 */
@Composable
fun Figure(strength: () -> Float, modifier: Modifier = Modifier) = Canvas(modifier) {
    val scale = minOf(size.width / WIDTH, size.height / HEIGHT)
    withTransform({
        translate(size.width / 2, size.height - 6 * scale)
        scale(scale, scale, Offset.Zero)
    }) { man(strength()) }
}

private fun DrawScope.man(strength: Float) {
    // A little more than 1 while he springs up.
    val s = strength.coerceIn(0f, 1.15f)
    val pale = s.coerceAtMost(1f)
    val light = Offset(0f, -84f)
    drawCircle(Brush.radialGradient(listOf(Dawn.copy(alpha = .5f * pale), Color.Transparent), light, 62f), 62f, light)
    val risen = ((s - .55f) / .45f).coerceAtLeast(0f)
    if (risen > 0f) star(light, 36f * risen, Dawn.copy(alpha = .3f))
    drawOval(Color.Black, Offset(-lerp(18f, 30f, s), -3f), Size(2 * lerp(18f, 30f, s), 7f), alpha = .25f)
    val height = lerp(.86f, 1f, s)
    withTransform({ scale(height, height, Offset.Zero) }) {
        val trousers = lerp(Color(0xFF93A5A7), Cream, pale)
        for (side in listOf(-1, 1)) {
            val foot = Offset(side * lerp(6f, 13f, s), -5f)
            drawLine(trousers, Offset(side * lerp(4.5f, 7f, s), HIP), foot, lerp(8f, 13f, s), StrokeCap.Round)
            drawLine(Hair, foot + Offset(0f, 3f), foot + Offset(side * 5f, 3f), 6f, StrokeCap.Round)
        }
        // He bends forward from the hips.
        rotate(lerp(9f, 0f, s), Offset(0f, HIP)) { upperBody(s, pale) }
    }
}

private fun DrawScope.upperBody(s: Float, pale: Float) {
    val shirt = lerp(Dull, Bright, pale)
    val shoulder = lerp(11f, 24f, s)
    val waist = lerp(9f, 13f, s)
    arms(s, shoulder, lerp(shirt, Color.Black, .12f))
    drawLine(Skin, Offset(0f, SHOULDER - 8), Offset(0f, SHOULDER + 4), lerp(6f, 11f, s), StrokeCap.Butt)
    drawPath(Path().apply {
        moveTo(-waist, HIP + 4)
        lineTo(-shoulder, SHOULDER + 7)
        quadraticTo(-shoulder, SHOULDER - 1, -shoulder + 8, SHOULDER - 1)
        lineTo(shoulder - 8, SHOULDER - 1)
        quadraticTo(shoulder, SHOULDER - 1, shoulder, SHOULDER + 7)
        lineTo(waist, HIP + 4)
        close()
    }, shirt)
    drawLine(lerp(shirt, Dawn, pale), Offset(-waist, HIP + 1), Offset(waist, HIP + 1), 5f)
    // His head hangs at first.
    withTransform({
        translate(lerp(5f, 0f, s), SHOULDER - lerp(13f, 21f, s))
        rotate(lerp(16f, 0f, s), Offset.Zero)
    }) { head(pale) }
}

/** They hang down, then rest on the hips, and show their strength in the end. */
private fun DrawScope.arms(s: Float, shoulder: Float, sleeve: Color) = listOf(-1, 1).forEach { side ->
    fun at(weak: Offset, middle: Offset, strong: Offset) =
        (if (s < .5f) lerp(weak, middle, s * 2) else lerp(middle, strong, s * 2 - 1)).let { Offset(side * it.x, it.y) }
    val start = Offset(side * (shoulder - 4), SHOULDER + 6)
    val elbow = at(Offset(shoulder - 1, -82f), Offset(shoulder + 10, -80f), Offset(shoulder + 16, -98f))
    val hand = at(Offset(shoulder - 2, -62f), Offset(shoulder - 4, -66f), Offset(shoulder + 11, -121f))
    drawLine(sleeve, start, elbow, lerp(6f, 14f, s), StrokeCap.Round)
    drawLine(Skin, elbow, hand, lerp(4.5f, 9.5f, s), StrokeCap.Round)
    drawCircle(Skin, lerp(3.4f, 6.5f, s), hand)
}

private fun lerp(a: Offset, b: Offset, part: Float) = a + (b - a) * part

private fun DrawScope.head(pale: Float) {
    drawCircle(Skin, 11.5f, Offset.Zero)
    drawPath(beard, Hair)
    drawPath(hair, Hair)
    val pen = Stroke(1.3f, cap = StrokeCap.Round)
    for (side in listOf(-1, 1)) {
        drawCircle(Hair, 1.3f, Offset(side * 4f, -1f))
        // Worried at first, calm in the end.
        val inner = Offset(side * 2.2f, lerp(-5.6f, -4.7f, pale))
        drawLine(Hair, inner, Offset(side * 6f, lerp(-4f, -4.9f, pale)), 1.2f, StrokeCap.Round)
    }
    val corner = lerp(6.3f, 5f, pale)
    val mouth = Path().apply {
        moveTo(-2.8f, corner)
        quadraticTo(0f, lerp(5.6f, 8.4f, pale), 2.8f, corner)
    }
    drawPath(mouth, Hair, style = pen)
}
