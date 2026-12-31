package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region
import kotlin.math.abs

/**
 * A few columns of a picture of the screen, to tell exactly how far a page went between two of them. Apps are vague
 * about scrolling. [columns] holds the colours of each column from top to bottom. What is in [covered] doesn't count.
 */
class PageLines(private val width: Int, private val height: Int, private val columns: List<IntArray>, private val covered: List<Region>) {

    /**
     * How far down the page went from [old] to this one. It should be about [expected]. Null if that can't be told,
     * for example because it is another page.
     */
    fun wayFrom(old: PageLines, expected: Int): Int? {
        if (width != old.width || height != old.height || columns.size != old.columns.size) return null
        val best = (expected - REACH..expected + REACH).step(COARSE).minByOrNull { differenceAt(it, old) } ?: return null
        val exact = (best - COARSE..best + COARSE).minByOrNull { differenceAt(it, old) } ?: return null
        return exact.takeIf { differenceAt(it, old) <= SAME }
    }

    private fun differenceAt(way: Int, old: PageLines): Int {
        var sum = 0L
        var count = 0
        for (column in columns.indices) {
            val x = xOf(column)
            val here = covered.filter { x in it.left until it.right }
            val there = old.covered.filter { x in it.left until it.right }
            for (y in maxOf(0, way) until minOf(height, height + way) step EVERY) {
                if (here.any { y in it.top until it.bottom } || there.any { y - way in it.top until it.bottom }) continue
                val now = columns[column][y]
                if (!hasEdgeAt(columns[column], y)) continue
                sum += minOf(distance(now, old.columns[column][y - way]), MOST)
                count++
            }
        }
        return if (count < ENOUGH) Int.MAX_VALUE else (sum / count).toInt()
    }

    /** Plain areas look the same wherever they go. Both sides of an edge count, or it could be off to one side. */
    private fun hasEdgeAt(column: IntArray, y: Int) =
        y >= EDGE && distance(column[y], column[y - EDGE]) >= TEXTURE ||
            y + EDGE < height && distance(column[y], column[y + EDGE]) >= TEXTURE

    private fun xOf(column: Int) = xOf(column, columns.size, width)

    private fun distance(a: Int, b: Int) =
        abs((a shr 16 and 0xFF) - (b shr 16 and 0xFF)) + abs((a shr 8 and 0xFF) - (b shr 8 and 0xFF)) + abs((a and 0xFF) - (b and 0xFF))

    companion object {
        const val COLUMNS = 24

        fun xOf(column: Int, columns: Int, width: Int) = (2 * column + 1) * width / (2 * columns)

        /** How far off apps are at most, in pixels. */
        private const val REACH = 280
        private const val COARSE = 4
        private const val EVERY = 3
        private const val EDGE = 6
        private const val TEXTURE = 24
        private const val MOST = 150

        /** Fewer points with something on them don't tell anything. */
        private const val ENOUGH = 60
        private const val SAME = 45
    }
}
