package com.kvrae.faraj.domain.detection

import kotlin.math.max
import kotlin.math.min

/** Where a model found something, and how certain it is. */
data class Box(val score: Float, val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width get() = right - left
    val height get() = bottom - top
    val centerX get() = (left + right) / 2
    val centerY get() = (top + bottom) / 2
    val area get() = width * height

    /** The size of the part that both boxes cover. */
    fun shared(other: Box): Float {
        val width = min(right, other.right) - max(left, other.left)
        val height = min(bottom, other.bottom) - max(top, other.top)
        return if (width <= 0 || height <= 0) 0f else width * height
    }

    /** From 0, apart, to 1, the same place. */
    fun overlap(other: Box): Float {
        val shared = shared(other)
        return if (shared == 0f) 0f else shared / (area + other.area - shared)
    }

    /** Undoes shrinking by [scale] of a picture that began at [x], [y]. */
    fun enlarged(scale: Float, x: Float = 0f, y: Float = 0f) =
        Box(score, left / scale + x, top / scale + y, right / scale + x, bottom / scale + y)

    /** The part inside a [width] x [height] picture, or null if there is none. */
    fun regionIn(width: Int, height: Int): Region? = Region(
        left.toInt().coerceIn(0, width),
        top.toInt().coerceIn(0, height),
        right.toInt().coerceIn(0, width),
        bottom.toInt().coerceIn(0, height)
    ).takeIf { it.right > it.left && it.bottom > it.top }
}
