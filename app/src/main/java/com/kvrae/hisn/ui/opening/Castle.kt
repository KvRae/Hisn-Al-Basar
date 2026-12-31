package com.kvrae.hisn.ui.opening

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import com.kvrae.hisn.ui.common.NightLand

private const val RIM = 2.5f
private const val FOOT = 24f

private val keep = Path().apply { tower(-17f, -84f, 34f, 4); tower(-33f, -56f, 14f, 2); tower(19f, -56f, 14f, 2) }
private val wall = Path().apply {
    tower(-40f, -26f, 80f, 9); tower(-57f, -50f, 20f, 3); tower(37f, -50f, 20f, 3); tower(-13f, -34f, 26f, 3)
}
/** From the family downwards, in the order in which they are lit. */
private val lights = run {
    val windows = listOf(-10.5f to -50f, 5.5f to -50f, -49.5f to -36f, 44.5f to -36f, -49.5f to -18f, 44.5f to -18f)
    windows.map { (x, y) -> path("M$x ${y}v-5a2.500 3 0 0 1 5 0v5z") } + path("M-7 4v-14a7 9 0 0 1 14 0v14z")
}
private val portcullis = path("M-2.500 4V-18M2.500 4V-18M-7 -8H7M-7 -2H7")
private val flags = Path().apply {
    for ((x, top) in listOf(0 to -90, -47 to -56, 47 to -56)) addPath(path("M$x ${top - 20}q7 -4 15 1q-6 2 -6 5q-5 -1 -9 2z"))
}
private val stones = Path().apply {
    val places = listOf(-15f to -74f, 10f to -72f, -14f to -63f, 11f to -61f, -4f to -53f, -16f to -45f, 1f to -44f, 12f to -46f)
    for ((x, y) in places) addPath(path("M$x ${y}h3.500v1.500h-3.500zM${x + 1.5f} ${y + 2}h3.500v1.500h-3.500z"))
}
private val poles = path("M0 -90v-20M-47 -56v-20M47 -56v-20")

/** So high is the castle with its flags, above its gate at 0, 0. */
const val CASTLE_HEIGHT = 112f

/** The castle of the website, with a family at home in its keep. The lower the light of [dawn], the darker it stands before the sky. */
fun DrawScope.castle(dawn: Float, evening: Evening) {
    val front = lerp(NightLand.castle, Color(0xFF4A2430), dawn)
    drawPath(poles, front, style = Stroke(1.6f))
    drawPath(flags, lerp(Color(0xFF6B3130), Color(0xFFA2482F), dawn))
    drawPath(keep, lerp(Color(0xFF46303C), Color(0xFF6D3540), dawn))
    drawPath(stones, Color.White, alpha = .05f)
    familyRoom(evening, lerp(Color(0xFF6D3540), Color(0xFF8E4A50), dawn))
    drawPath(wall, front)
    val unlit = lerp(front, Color.Black, .3f)
    for ((i, window) in lights.withIndex()) drawPath(window, lerp(unlit, Color(0xFFFFD48F), evening.light(i, lights.size)))
    drawPath(portcullis, front, style = Stroke(1.2f))
}

/** A tower with a rim and [teeth] battlements. */
private fun Path.tower(left: Float, top: Float, width: Float, teeth: Int) {
    addRect(Rect(left, top + 5, left + width, FOOT))
    addRect(Rect(left - RIM, top, left + width + RIM, top + 6))
    val tooth = (width + 2 * RIM) / (2 * teeth - 1)
    repeat(teeth) { addRect(Rect(Offset(left - RIM + 2 * it * tooth, top - 5), Size(tooth, 6f))) }
}

internal fun path(data: String) = PathParser().parsePathString(data).toPath()
