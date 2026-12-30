package com.kvrae.hisn.domain.detection

/**
 * What to cover for these [people]: whoever fills most of a picture takes all of it along, and next to words only the
 * people are covered. Nothing reaches out of their picture, which [pictureAround] finds. With [whole], the picture is
 * always covered. The screen is [screen] pixels large.
 */
fun covering(people: List<Region>, screen: Long, whole: Boolean, pictureAround: (Region) -> Region?): List<Region> =
    people.groupBy(pictureAround).flatMap { (picture, inIt) ->
        if (picture == null) return@flatMap together(inIt)
        val inside = inIt.mapNotNull { it.within(picture) }
        val isFull = inside.sumOf { it.size } >= picture.size * MOST_OF_PICTURE && picture.size <= screen * MOST_OF_SCREEN
        if (whole || isFull) listOf(picture) else together(inside)
    }

/** Joins people who are close together, or there would be gaps between them. */
fun together(people: List<Region>): List<Region> {
    val groups = people.toMutableList()
    while (true) {
        val (one, other) = groups.withIndex().firstNotNullOfOrNull { (i, a) ->
            groups.drop(i + 1).firstOrNull(a::isNextTo)?.let { a to it }
        } ?: return groups
        groups -= setOf(one, other)
        groups += one and other
    }
}

private fun Region.isNextTo(other: Region): Boolean {
    val gap = minOf(right - left, bottom - top, other.right - other.left, other.bottom - other.top) / NEAR
    val isNear = Region(left - gap, top - gap, right + gap, bottom + gap).overlaps(other)
    // Someone small beside someone large would take along much that shows nobody.
    return isNear && (this and other).size <= (size + other.size) * MOST_EXTRA
}

private const val MOST_OF_PICTURE = .5
private const val MOST_OF_SCREEN = .7
private const val MOST_EXTRA = 1.3
private const val NEAR = 5
