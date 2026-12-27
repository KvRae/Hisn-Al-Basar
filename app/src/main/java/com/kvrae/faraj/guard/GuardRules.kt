package com.kvrae.faraj.guard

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

enum class Alert { NONE, ON_BREAK, STOPPED }

fun alertFor(wanted: Boolean, serviceOn: Boolean, breakUntil: Long, now: Long): Alert = when {
    !wanted || serviceOn -> Alert.NONE
    BreakPolicy.isOnBreak(breakUntil, now) -> Alert.ON_BREAK
    else -> Alert.STOPPED
}

/**
 * Picks the app to scan for, or null when nothing visible needs scanning. In split screen, a
 * skipped app must not shield the app next to it.
 */
fun appToScan(active: String?, visible: List<String>, skipped: Set<String>): String? =
    if (active != null && active !in skipped) active else visible.firstOrNull { it !in skipped }
