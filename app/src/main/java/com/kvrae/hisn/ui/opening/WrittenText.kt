package com.kvrae.hisn.ui.opening

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.theme.Dawn
import java.text.BreakIterator

/** Made for the Quran, with all its vowel and pause signs. */
private val verseStyle = TextStyle(
    fontFamily = FontFamily(Font(R.font.amiri_quran)), fontSize = 27.sp, lineHeight = 70.sp,
    textAlign = TextAlign.Center, textDirection = TextDirection.Rtl,
)

/**
 * Arabic that appears letter by letter. All of it is laid out from the start and then uncovered:
 * adding letters one by one would change the shape of the joined ones and move the lines.
 */
@Composable
fun WrittenText(text: String, written: () -> Float, modifier: Modifier = Modifier) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val ends = remember(text) { letterEnds(text) }
    Text(
        text,
        modifier.drawWithContent {
            val count = (written() * ends.size).toInt()
            if (count == ends.size) drawContent()
            else if (count > 0) layout?.let { drawUpTo(ends[count - 1], it) }
        },
        color = Color.White, style = verseStyle, onTextLayout = { layout = it }
    )
}

/** Where each letter ends, together with the signs above and below it. */
private fun letterEnds(text: String): List<Int> {
    val letters = BreakIterator.getCharacterInstance().apply { setText(text) }
    return generateSequence { letters.next().takeIf { it != BreakIterator.DONE } }.toList()
}

private fun ContentDrawScope.drawUpTo(end: Int, layout: TextLayoutResult) {
    val current = layout.getLineForOffset(end - 1)
    val pen = layout.getHorizontalPosition(end, usePrimaryDirection = true)
        .takeIf { layout.getLineForOffset(end) == current } ?: layout.getLineLeft(current)
    val top = layout.getLineTop(current)
    val bottom = layout.getLineBottom(current)
    if (current > 0) clipRect(bottom = top) { this@drawUpTo.drawContent() }
    clipRect(left = pen, top = top, bottom = bottom) { this@drawUpTo.drawContent() }
    // The pen, in the colour of the logo.
    val height = (bottom - top) * .42f
    drawRect(Dawn, Offset(pen - 5.dp.toPx(), top + (bottom - top - height) / 2), Size(2.dp.toPx(), height))
}
