package com.kvrae.hisn.ui.opening

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.hisn.R

/** Made for the Quran, with all its vowel and pause signs. */
private val verseStyle = TextStyle(
    fontFamily = FontFamily(Font(R.font.amiri_quran)), fontSize = 27.sp, lineHeight = 70.sp,
    textAlign = TextAlign.Center, textDirection = TextDirection.Rtl,
)

/** So wide is the edge in which letters fade in: about three of them at a time. */
private val SOFT_EDGE = 56.dp
private val layer = Paint()

/**
 * Arabic that appears letter by letter, each one fading in softly. All of it is laid out from the
 * start and then uncovered: adding letters one by one would change the shape of the joined ones and
 * move the lines.
 */
@Composable
fun WrittenText(text: String, written: () -> Float, modifier: Modifier = Modifier) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text,
        modifier.drawWithContent {
            val done = written()
            if (done >= 1f) drawContent()
            else if (done > 0f) layout?.let { uncover(done, it) }
        },
        color = Color.White, style = verseStyle, onTextLayout = { layout = it }
    )
}

/** Lines follow one another at the same speed, whatever their length. */
private fun ContentDrawScope.uncover(done: Float, layout: TextLayoutResult) {
    val edge = SOFT_EDGE.toPx()
    val widths = List(layout.lineCount) { layout.getLineRight(it) - layout.getLineLeft(it) }
    var way = done * (widths.sum() + edge)
    for ((line, width) in widths.withIndex()) {
        if (way <= 0f) return
        val top = layout.getLineTop(line)
        val bottom = layout.getLineBottom(line)
        if (way >= width + edge) clipRect(top = top, bottom = bottom) { this@uncover.drawContent() }
        else {
            val start = layout.getLineRight(line) - way
            val fade = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), start, start + edge)
            drawIntoCanvas { it.saveLayer(Rect(0f, top, size.width, bottom), layer) }
            clipRect(top = top, bottom = bottom) {
                this@uncover.drawContent()
                drawRect(fade, blendMode = BlendMode.DstIn)
            }
            drawIntoCanvas { it.restore() }
        }
        way -= width
    }
}
