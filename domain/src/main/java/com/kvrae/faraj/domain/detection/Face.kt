package com.kvrae.faraj.domain.detection

import kotlin.math.max
import kotlin.math.min

data class Face(val score: Float, val left: Float, val top: Float, val right: Float, val bottom: Float) {
    private val area get() = (right - left) * (bottom - top)

    fun overlap(other: Face): Float {
        val width = min(right, other.right) - max(left, other.left)
        val height = min(bottom, other.bottom) - max(top, other.top)
        if (width <= 0 || height <= 0) return 0f
        return width * height / (area + other.area - width * height)
    }

    /** The face with hair, neck and shoulders, in pixels of a [width] x [height] picture at 1/[scale]. */
    fun surroundings(scale: Float, width: Int, height: Int): Region? {
        val w = right - left
        val h = bottom - top
        val region = Region(
            ((left - w * 0.45f) / scale).toInt().coerceIn(0, width),
            ((top - h * 0.5f) / scale).toInt().coerceIn(0, height),
            ((right + w * 0.45f) / scale).toInt().coerceIn(0, width),
            ((bottom + h * 0.6f) / scale).toInt().coerceIn(0, height)
        )
        return region.takeIf { it.right > it.left && it.bottom > it.top }
    }
}
