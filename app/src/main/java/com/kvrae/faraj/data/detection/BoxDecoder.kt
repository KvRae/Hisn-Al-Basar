package com.kvrae.faraj.data.detection

import com.kvrae.faraj.domain.detection.Box
import kotlin.math.exp
import kotlin.math.sqrt

private val STRIDES = intArrayOf(8, 16, 32)

/** Reads the output of tools/convert_face_model.py: score squared, then the box. */
fun decodeFaces(output: FloatArray, width: Int, height: Int, threshold: Float): List<Box> =
    decode(output, width, height, numbers = 5, box = 1, threshold, sameAbove = 0.3f) {
        sqrt(output[it].coerceIn(0f, 1f))
    }

/** Reads the output of YOLOX: the box, any object, then 80 kinds of object. A person comes first. */
fun decodeBodies(output: FloatArray, width: Int, height: Int, threshold: Float): List<Box> =
    decode(output, width, height, numbers = 85, box = 0, threshold, sameAbove = 0.5f) {
        output[it + 4] * output[it + 5]
    }

/**
 * Both models give [numbers] per grid cell, for strides 8, 16 and 32 in turn. The box is x, y, log
 * width and log height. Boxes that overlap more than [sameAbove] become the most certain one.
 */
private inline fun decode(
    output: FloatArray, width: Int, height: Int, numbers: Int, box: Int,
    threshold: Float, sameAbove: Float, scoreAt: (Int) -> Float,
): List<Box> {
    require(output.size == STRIDES.sumOf { (width / it) * (height / it) } * numbers)
    val found = mutableListOf<Box>()
    var at = 0
    for (stride in STRIDES) for (row in 0 until height / stride) for (column in 0 until width / stride) {
        val score = scoreAt(at)
        if (score >= threshold) {
            val x = (column + output[at + box]) * stride
            val y = (row + output[at + box + 1]) * stride
            val halfWidth = exp(output[at + box + 2]) * stride / 2
            val halfHeight = exp(output[at + box + 3]) * stride / 2
            found += Box(score, x - halfWidth, y - halfHeight, x + halfWidth, y + halfHeight)
        }
        at += numbers
    }
    val kept = mutableListOf<Box>()
    for (next in found.sortedByDescending { it.score }) {
        if (kept.none { it.overlap(next) > sameAbove }) kept += next
    }
    return kept
}
