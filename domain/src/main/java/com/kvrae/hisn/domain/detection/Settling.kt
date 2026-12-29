package com.kvrae.hisn.domain.detection

/** Whether both are about the same thing, seen twice. */
fun Region.isAbout(other: Region): Boolean {
    val width = minOf(right, other.right) - maxOf(left, other.left)
    val height = minOf(bottom, other.bottom) - maxOf(top, other.top)
    if (width <= 0 || height <= 0) return false
    val shared = width.toLong() * height
    return shared * 3 >= size + other.size - shared
}

/**
 * This area on its way from [before], with [part] of the way done. It grows at once, so nobody is
 * uncovered, and shrinks gently, so it doesn't jump.
 */
fun Region.settlingFrom(before: Region, part: Float): Region {
    fun between(from: Int, to: Int) = from + ((to - from) * part.coerceIn(0f, 1f)).toInt()
    return Region(
        minOf(left, between(before.left, left)), minOf(top, between(before.top, top)),
        maxOf(right, between(before.right, right)), maxOf(bottom, between(before.bottom, bottom))
    )
}

private val Region.size get() = (right - left).toLong() * (bottom - top)
