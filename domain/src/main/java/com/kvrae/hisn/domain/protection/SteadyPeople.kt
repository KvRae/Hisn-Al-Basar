package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.detection.isAbout

/**
 * Remembers who was found, because the models overlook someone now and then. As long as the same picture is
 * there, one look that found somebody counts for more than others that didn't. Not thread safe.
 */
class SteadyPeople {
    /** [area] may reach outside the screen. [missed] counts the looks in a row that didn't find them. */
    private class Known(val area: Region, val swatch: Swatch, val missed: Int = 0)

    private var known = emptyList<Known>()
    private var seenAt = Whereabouts.START

    /** Someone was overlooked in a picture that has changed a little. Another look will tell. */
    val isUnsure get() = known.any { it.missed > 0 }

    /** Everyone to cover, after a look that [found] these when everything was [at] there. */
    fun after(found: List<Region>, at: Whereabouts, width: Int, height: Int, colourAt: (x: Int, y: Int) -> Int?): List<Region> {
        val screen = Region(0, 0, width, height)
        val rest = found.toMutableList()
        val stayed = known.mapNotNull { old ->
            val area = old.area.movedBy(at.wayOf(old.area, seenAt))
            if (!area.overlaps(screen)) return@mapNotNull null
            val swatch = Swatch.of(area, colourAt)
            val difference = old.swatch.differenceTo(swatch)
            val again = rest.find { it.isAbout(area) }
            when {
                difference == null -> null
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
        return known.mapNotNull { it.area.within(screen) }.distinct()
    }

    fun forget() {
        known = emptyList()
        seenAt = Whereabouts.START
    }

    private companion object {
        /** Up to here, two swatches show the same picture. A page that moves is never seen in quite the same place. */
        const val SAME = 14

        /** From here on, they have nothing to do with each other. */
        const val ANOTHER = 50

        /** So many looks in a row have to find nobody, for example in a video. */
        const val MOST_MISSED = 3
    }
}

private fun Region.movedBy(way: Shift) = Region(left + way.x, top + way.y, right + way.x, bottom + way.y)

private fun Region.and(other: Region) =
    Region(minOf(left, other.left), minOf(top, other.top), maxOf(right, other.right), maxOf(bottom, other.bottom))

private fun Region.within(screen: Region) = Region(
    maxOf(left, screen.left), maxOf(top, screen.top), minOf(right, screen.right), minOf(bottom, screen.bottom)
).takeIf { it.right > it.left && it.bottom > it.top }
