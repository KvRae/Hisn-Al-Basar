package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region
import kotlin.math.abs

/** The colours of one area in a coarse grid. Those outside the screen are null. */
class Swatch(private val colours: List<Int?>) {

    /** From 0, the same picture, to 255. Null if too little of both can be seen to tell. */
    fun differenceTo(other: Swatch): Int? {
        val seen = colours.zip(other.colours) { a, b -> if (a == null || b == null) null else difference(a, b) }.filterNotNull()
        return if (seen.size * LEAST_SEEN < colours.size) null else seen.average().toInt()
    }

    companion object {
        private const val SIDE = 8

        /** One part in so many has to be visible. */
        private const val LEAST_SEEN = 16

        /** The colours of [area], which may reach outside the screen. [colourAt] gives null there. */
        fun of(area: Region, colourAt: (x: Int, y: Int) -> Int?) = Swatch(List(SIDE * SIDE) { i ->
            fun middle(from: Int, to: Int, cell: Int) = from + (to - from) * (2 * cell + 1) / (2 * SIDE)
            colourAt(middle(area.left, area.right, i % SIDE), middle(area.top, area.bottom, i / SIDE))
        })

        private fun difference(a: Int, b: Int) =
            listOf(16, 8, 0).sumOf { abs((a shr it and 0xFF) - (b shr it and 0xFF)) } / 3
    }
}
