package com.kvrae.faraj.domain.protection

/** Banking breaks. Times are wall-clock milliseconds, so they survive a restart. */
object BreakPolicy {
    const val LENGTH_MS = 5 * 60_000L
    const val MAX_PER_DAY = 2
    private const val DAY_MS = 24 * 60 * 60_000L

    /** Breaks that still count. Starts "in the future" do too, so moving the clock back is no trick. */
    fun recent(starts: Set<Long>, now: Long): Set<Long> = starts.filter { now - it < DAY_MS }.toSet()

    fun left(starts: Set<Long>, now: Long): Int = (MAX_PER_DAY - recent(starts, now).size).coerceAtLeast(0)

    fun isOnBreak(until: Long, now: Long): Boolean = now < until && until - now <= LENGTH_MS
}
