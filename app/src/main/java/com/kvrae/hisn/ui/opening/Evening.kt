package com.kvrae.hisn.ui.opening

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

/**
 * One moment of the evening that the opening tells, with everything from 0 to 1: a [shadow] comes out of the boy's screen, he lowers
 * his [gaze], and the star of Hisn has [covered] the screen. Then the windows of the fortress are [lit], one after another.
 */
data class Evening(val seconds: Float, val shadow: Float, val gaze: Float, val covered: Float, val lit: Float) {
    /** How dark it is in the room. */
    val dark get() = shadow * (1 - covered)

    /** The light in window [index] of [count]. */
    fun light(index: Int, count: Int) = ((lit * (count + 1) - index) / 2).coerceIn(0f, 1f)
}

private val Night = Color(0xFF14101F)

/** The screen of the boy, in the measures of the room. */
private val source = Offset(-13f, -42f)
private val corners = listOf(Offset(-70f, -120f), Offset(66f, -126f), Offset(-76f, -30f), Offset(74f, -44f), Offset(4f, -160f))

/** The light in the room fails. */
fun DrawScope.dusk(evening: Evening) {
    if (evening.dark > 0f) drawRect(Night, Offset(-80f, -170f), Size(160f, 170f), alpha = .62f * evening.dark)
}

/** Shadows creep from the screen into the corners, and the star that covers it drives them out. */
fun DrawScope.shadows(evening: Evening) {
    if (evening.dark <= 0f) return
    for ((i, corner) in corners.withIndex()) {
        val place = lerp(source, corner, evening.shadow * (1 + evening.covered))
        val reach = (18f + 4 * i) + 34 * evening.shadow
        drawCircle(Brush.radialGradient(listOf(Night, Color.Transparent), place, reach), reach, place, alpha = .8f * evening.dark)
    }
}

/** The star of Hisn goes out from the screen as a ring of light. */
fun DrawScope.ring(evening: Evening) {
    val out = evening.covered
    if (out <= 0f || out >= 1f) return
    val half = 5 + 95 * out
    for (turn in listOf(0f, 45f)) rotate(turn, source) {
        drawRect(
            Color(0xFFFFF3DC), source - Offset(half, half), Size(2 * half, 2 * half),
            alpha = .9f * (1 - out), style = Stroke(1.5f + 3 * (1 - out))
        )
    }
}
