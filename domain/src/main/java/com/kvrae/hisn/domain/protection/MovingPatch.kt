package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region

/** People this near to the edge of the screen are taken as cut off. Bars can be there too. */
private const val EDGE = .12f

/** How much longer someone who was cut off gets, as a part of what was seen. More would cover the page. */
private const val HIDDEN_PART = .25f

/** How far a patch reaches ahead at most, as a part of the screen. */
private const val FURTHEST_AHEAD = .05f

/**
 * Where the patch on this area belongs after the page went [way]. It reaches a little [ahead], to where the
 * page is once it is drawn, and grows as someone who was cut off by the edge of the screen comes into view.
 */
fun Region.after(way: Shift, ahead: Shift, screenHeight: Int): Region {
    val limit = (screenHeight * FURTHEST_AHEAD).toInt()
    val x = ahead.x.coerceIn(-limit, limit)
    val y = ahead.y.coerceIn(-limit, limit)
    val hidden = ((bottom - top) * HIDDEN_PART).toInt()
    val below = if (bottom > screenHeight * (1 - EDGE)) (-way.y).coerceIn(0, hidden) else 0
    val above = if (top < screenHeight * EDGE) way.y.coerceIn(0, hidden) else 0
    return Region(
        left + way.x + minOf(x, 0), top + way.y + minOf(y, 0) - above,
        right + way.x + maxOf(x, 0), bottom + way.y + maxOf(y, 0) + below
    )
}
