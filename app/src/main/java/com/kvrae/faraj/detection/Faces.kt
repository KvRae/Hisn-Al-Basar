package com.kvrae.faraj.detection

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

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

private val STRIDES = intArrayOf(8, 16, 32)

/**
 * Reads the output of tools/convert_face_model.py: five numbers per grid cell, for strides 8, 16
 * and 32 in turn. Overlapping boxes for the same face are merged into the most certain one.
 */
fun decodeFaces(output: FloatArray, width: Int, height: Int, threshold: Float): List<Face> {
    require(output.size == STRIDES.sumOf { (width / it) * (height / it) } * 5)
    val found = mutableListOf<Face>()
    var at = 0
    for (stride in STRIDES) for (row in 0 until height / stride) for (column in 0 until width / stride) {
        val score = sqrt(output[at].coerceIn(0f, 1f))
        if (score >= threshold) {
            val x = (column + output[at + 1]) * stride
            val y = (row + output[at + 2]) * stride
            val halfWidth = exp(output[at + 3]) * stride / 2
            val halfHeight = exp(output[at + 4]) * stride / 2
            found += Face(score, x - halfWidth, y - halfHeight, x + halfWidth, y + halfHeight)
        }
        at += 5
    }
    val kept = mutableListOf<Face>()
    for (face in found.sortedByDescending { it.score }) {
        if (kept.none { it.overlap(face) > 0.3f }) kept += face
    }
    return kept
}
