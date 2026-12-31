package com.kvrae.hisn.domain.detection

/**
 * Finds the edges of a picture on the screen. An app fills what is around its pictures with exactly one colour, which
 * photos hardly ever do. [colours] is a copy of the screen of [width] x [height], made by leaving out pixels, never
 * by mixing them.
 */
class PictureEdges(private val colours: IntArray, private val width: Int, private val height: Int) {
    /** The colours that apps have painted large areas with. */
    private val plain: Set<Int> = HashMap<Int, Int>().apply {
        for (i in colours.indices step STEP) merge(colours[i], 1, Int::plus)
    }.filterValues { it * STEP >= colours.size * LEAST_PLAIN }.keys

    /** The picture that holds the middle of [part], in the pixels of this copy. It ends where the screen does. */
    fun around(part: Region): Region? {
        if (plain.isEmpty()) return null
        // Its outer parts may already lie beside the picture.
        val x = (part.right - part.left) / 4
        val y = (part.bottom - part.top) / 4
        val left = (part.left + x).coerceIn(0, width - 1)
        val right = (part.right - x).coerceIn(left + 1, width)
        val from = (part.top + y).coerceIn(0, height - 1)
        val to = (part.bottom - y).coerceIn(from + 1, height)
        val top = (from downTo 0).firstOrNull { isPlainRow(it, left, right) }?.plus(1) ?: 0
        val bottom = (to until height).firstOrNull { isPlainRow(it, left, right) } ?: height
        if (top >= bottom) return null
        val start = (left downTo 0).firstOrNull { isPlainColumn(it, top, bottom) }?.plus(1) ?: 0
        val end = (right until width).firstOrNull { isPlainColumn(it, top, bottom) } ?: width
        return Region(start, top, end, bottom).takeIf { start < end }
    }

    /**
     * All pictures at least [leastSide] wide and high. The page is cut along its plain rows, each piece along its
     * plain columns, and so on, until nothing is left to cut. Words fall apart into lines, which are too low.
     */
    fun all(leastSide: Int): List<Region> = if (plain.isEmpty()) emptyList() else buildList {
        cut(Region(0, 0, width, height), byRows = true, isUncut = false, leastSide)
    }

    /** [isUncut] is set if [part] couldn't be cut the other way. */
    private fun MutableList<Region>.cut(part: Region, byRows: Boolean, isUncut: Boolean, leastSide: Int) {
        val pieces =
            if (byRows) runs(part.top, part.bottom) { isPlainRow(it, part.left, part.right) }
                .map { part.copy(top = it.first, bottom = it.last + 1) }
            else runs(part.left, part.right) { isPlainColumn(it, part.top, part.bottom) }
                .map { part.copy(left = it.first, right = it.last + 1) }
        if (isUncut && pieces.singleOrNull() == part) add(part)
        else pieces.filter { it.right - it.left >= leastSide && it.bottom - it.top >= leastSide }
            .forEach { cut(it, !byRows, it == part, leastSide) }
    }

    /** The stretches between [from] and [to] without anything plain. */
    private inline fun runs(from: Int, to: Int, isPlain: (Int) -> Boolean): List<IntRange> = buildList {
        var start = from
        for (i in from..to) if (i == to || isPlain(i)) {
            if (i > start) add(start until i)
            start = i + 1
        }
    }

    private fun isPlainRow(y: Int, left: Int, right: Int) = isPlain(right - left) { colours[y * width + left + it] }

    private fun isPlainColumn(x: Int, top: Int, bottom: Int) = isPlain(bottom - top) { colours[(top + it) * width + x] }

    private inline fun isPlain(length: Int, colour: (Int) -> Int): Boolean {
        val first = colour(length / 2)
        if (first !in plain) return false
        var others = 0
        for (i in 0 until length) if (colour(i) != first) others++
        return others <= length * MOST_OTHERS
    }

    private companion object {
        const val STEP = 7

        /** Part of the screen that one colour has to fill. */
        const val LEAST_PLAIN = .03f

        /** Something small may reach into the space between two pictures. */
        const val MOST_OTHERS = .05f
    }
}
