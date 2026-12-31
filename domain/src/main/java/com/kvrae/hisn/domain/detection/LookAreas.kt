package com.kvrae.hisn.domain.detection

/** More pictures than this are hardly ever on one screen, and each takes time. */
private const val MOST_PICTURES = 20

/** A picture so much longer than wide would be squashed too much. */
private const val LONG = 2

/**
 * Where to look on a [width] x [height] screen, the largest [pictures] first. By itself, a thumbnail is easy to judge; in
 * a large area with others around it, it is lost. The areas of [scanRegions] follow where the pictures leave most
 * of them out, because something dark on a dark page can't be told from the page.
 */
fun lookAreas(pictures: List<Region>, width: Int, height: Int, thorough: Boolean): List<Region> {
    val largest = pictures.sortedByDescending { it.size }.take(MOST_PICTURES)
    val areas = scanRegions(width, height, thorough)
    return largest.flatMap(::piecesOf) +
        if (thorough || largest.size < pictures.size) areas
        else areas.filter { area -> largest.sumOf { it.within(area)?.size ?: 0 } * 3 < area.size }
}

/** Whether this is nearly the same area as [other]. */
fun Region.matches(other: Region): Boolean {
    val shared = within(other)?.size ?: 0
    return shared * 10 >= (size + other.size - shared) * 9
}

private fun piecesOf(picture: Region): List<Region> {
    val width = picture.right - picture.left
    val height = picture.bottom - picture.top
    if (maxOf(width, height) < minOf(width, height) * LONG) return listOf(picture)
    return scanRegions(width, height, thorough = false).map {
        Region(it.left + picture.left, it.top + picture.top, it.right + picture.left, it.bottom + picture.top)
    }
}
