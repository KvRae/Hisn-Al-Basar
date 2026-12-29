package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region
import kotlin.math.abs

/** How far something moved, in pixels. */
data class Shift(val x: Int, val y: Int) {
    operator fun plus(other: Shift) = Shift(x + other.x, y + other.y)
    operator fun minus(other: Shift) = Shift(x - other.x, y - other.y)

    fun halfwayTo(other: Shift) = Shift((x + other.x) / 2, (y + other.y) / 2)

    companion object {
        val NONE = Shift(0, 0)

        /**
         * How far a thing on a page moved. Some apps report only its visible part, whose edge stays
         * at the edge of the screen, so the edge that moved further tells.
         */
        fun between(before: Region, after: Region) = Shift(
            further(after.left - before.left, after.right - before.right),
            further(after.top - before.top, after.bottom - before.bottom)
        )

        private fun further(a: Int, b: Int) = if (abs(a) >= abs(b)) a else b
    }
}

/**
 * Remembers where a page was lately, because a picture of the screen is only understood some time
 * after it was taken. Times are monotonic. Safe to use from several threads.
 */
class PageMotion {
    private val places = ArrayDeque<Pair<Long, Shift>>()

    @get:Synchronized
    val now: Shift get() = places.lastOrNull()?.second ?: Shift.NONE

    @Synchronized
    fun record(time: Long, place: Shift) {
        places.addLast(time to place)
        if (places.size > KEPT) places.removeFirst()
    }

    /** Where the page was at [time]. */
    @Synchronized
    fun at(time: Long): Shift =
        (places.lastOrNull { it.first <= time } ?: places.firstOrNull())?.second ?: Shift.NONE

    /** How far the page goes in [ms] at its present speed. */
    @Synchronized
    fun ahead(ms: Long): Shift {
        val (time, place) = places.lastOrNull() ?: return Shift.NONE
        val (before, from) = places.lastOrNull { it.first <= time - SPEED_MS } ?: return Shift.NONE
        val way = place - from
        return Shift((way.x * ms / (time - before)).toInt(), (way.y * ms / (time - before)).toInt())
    }

    /**
     * Lists give a thing that left the screen a new place at the other end, for something else. It then
     * seems to leap by more than [limit] against the way the page goes.
     */
    @Synchronized
    fun isLeapBack(place: Shift, limit: Int): Boolean {
        val speed = ahead(SPEED_MS)
        val leap = place - now
        return leap.y * speed.y.toLong() < 0 && abs(leap.y) > limit ||
            leap.x * speed.x.toLong() < 0 && abs(leap.x) > limit
    }

    /** Where the page is by [time], if it went on at the same speed since we last knew. */
    @Synchronized
    fun expectedAt(time: Long): Shift {
        val (known, place) = places.lastOrNull() ?: return Shift.NONE
        return if (time - known > KNOWN_MS) place else place + ahead(time - known)
    }

    private companion object {
        /** After this long, the page may well have stopped or turned around. */
        const val KNOWN_MS = 300L

        /** Long enough to even out apps that report their place only now and then. */
        const val SPEED_MS = 80L

        /** About three seconds. */
        const val KEPT = 200
    }
}
