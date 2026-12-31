package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.detection.isAbout

/**
 * Remembers who was found, because the models overlook someone now and then. As long as the same picture is
 * there, one look that found somebody counts for more than others that didn't. Not thread safe.
 */
class SteadyPeople {
    /** [area] is what was covered, and may reach outside the screen. [missed] counts the looks in a row that didn't find them. */
    private class Known(val area: Region, val swatch: Swatch, val missed: Int = 0)

    private var known = emptyList<Known>()
    private var seenAt = Whereabouts.START

    /** Someone was overlooked in a picture that has changed a little. Another look will tell. */
    val isUnsure get() = known.any { it.missed > 0 }

    /**
     * What to cover, after a look that [found] these people when everything was [at] there. [cover] tells how much to
     * cover for people, for example all of their picture. That is remembered, so the last bit of it stays covered too.
     */
    fun after(
        found: List<Region>, at: Whereabouts, width: Int, height: Int, colourAt: (x: Int, y: Int) -> Int?,
        cover: (List<Region>) -> List<Region> = { it },
    ): List<Region> {
        val screen = Region(0, 0, width, height)
        val rest = found.toMutableList()
        val stayed = known.mapNotNull { old ->
            val (area, difference) = old.lookFor(old.area.movedBy(at.wayOf(old.area, seenAt)), colourAt)
            if (!area.overlaps(screen)) return@mapNotNull null
            val again = rest.find { it.isAbout(area) }
            when {
                // Too little is left on the screen to tell.
                difference == null -> Known(area, old.swatch)
                // Now and then only a part of them is found, so keep all of it.
                difference <= SAME -> {
                    rest -= listOfNotNull(again).toSet()
                    val whole = again?.and(area) ?: area
                    Known(whole, if (whole == area) old.swatch else Swatch.of(whole, colourAt))
                }
                again != null || difference > ANOTHER || old.missed + 1 >= MOST_MISSED -> null
                else -> Known(area, old.swatch, old.missed + 1)
            }
        }
        known = stayed + rest.map { Known(it, Swatch.of(it, colourAt)) }
        seenAt = at
        val covered = cover(known.mapNotNull { it.area.within(screen) }.distinct())
        for (area in covered) remember(area, screen, colourAt)
        return covered
    }

    /** Where this is by now, and how different it looks. It should be at [expected], but apps are vague about scrolling. */
    private fun Known.lookFor(expected: Region, colourAt: (x: Int, y: Int) -> Int?): Pair<Region, Int?> {
        fun at(y: Int) = expected.movedBy(Shift(0, y)).let { it to swatch.differenceTo(Swatch.of(it, colourAt)) }
        val there = at(0)
        if (there.second.let { it == null || it <= SAME }) return there
        return NEARBY.map(::at).filter { (_, difference) -> difference != null && difference <= SAME }
            .minByOrNull { (_, difference) -> difference!! } ?: there
    }

    /** Whoever is in the covered [area] belongs to it from now on. */
    private fun remember(area: Region, screen: Region, colourAt: (x: Int, y: Int) -> Int?) {
        val inIt = known.filter { it.area.hasMiddleIn(area) }
        if (inIt.isEmpty()) return
        // On the screen, [area] knows best where the picture ends. What has left the screen is only remembered.
        val all = inIt.map { it.area }.reduce(Region::and)
        val whole = Region(
            if (area.left == screen.left) minOf(all.left, area.left) else area.left,
            if (area.top == screen.top) minOf(all.top, area.top) else area.top,
            if (area.right == screen.right) maxOf(all.right, area.right) else area.right,
            if (area.bottom == screen.bottom) maxOf(all.bottom, area.bottom) else area.bottom
        )
        if (inIt.singleOrNull()?.area == whole) return
        known = known - inIt.toSet() + Known(whole, Swatch.of(whole, colourAt), inIt.minOf { it.missed })
    }

    fun forget() {
        known = emptyList()
        seenAt = Whereabouts.START
    }

    private companion object {
        /** Up to here, two swatches show the same picture. A page that moves is never seen in quite the same place. */
        const val SAME = 14

        /** How far to look up and down for a picture that isn't quite where it should be, in pixels. */
        val NEARBY = (1..8).flatMap { listOf(it * 16, it * -16) }

        /** From here on, they have nothing to do with each other. */
        const val ANOTHER = 50

        /** So many looks in a row have to find nobody, for example in a video. */
        const val MOST_MISSED = 3
    }
}

private fun Region.hasMiddleIn(other: Region) =
    (left + right) / 2 in other.left..other.right && (top + bottom) / 2 in other.top..other.bottom

private fun Region.movedBy(way: Shift) = Region(left + way.x, top + way.y, right + way.x, bottom + way.y)
