package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region

/** A strip that scrolls sideways by itself, such as stories. It was at [area] when the page was at [page]. */
class Row(val area: Region, val page: Shift)

/** How far everything on the screen has moved: the [page], and in it the [row], which went [along]. */
data class Whereabouts(val page: Shift, val row: Row? = null, val along: Shift = Shift.NONE) {

    /** How far something went that was at [region] at the time of [earlier]. */
    fun wayOf(region: Region, earlier: Whereabouts): Shift {
        val way = page - earlier.page
        if (row == null || !row.holds(region, earlier.page)) return way
        // Another row starts from nothing.
        return way + along - (if (earlier.row === row) earlier.along else Shift.NONE)
    }

    companion object {
        val START = Whereabouts(Shift.NONE)
    }
}

/** Whether the middle of [region] was in this row when the page was at [pageThen]. */
fun Row.holds(region: Region, pageThen: Shift): Boolean {
    val moved = pageThen - page
    val x = (region.left + region.right) / 2 - moved.x
    val y = (region.top + region.bottom) / 2 - moved.y
    return x in area.left..area.right && y in area.top..area.bottom
}
