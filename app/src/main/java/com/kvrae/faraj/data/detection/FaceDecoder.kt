package com.kvrae.faraj.data.detection

import com.kvrae.faraj.domain.detection.Face
import kotlin.math.exp
import kotlin.math.sqrt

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
