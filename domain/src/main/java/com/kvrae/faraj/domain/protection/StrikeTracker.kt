package com.kvrae.faraj.domain.protection

/**
 * Locks an app after a detection: briefly at first, so it can't simply be reopened from Recents,
 * and for longer after repeated detections. Times are monotonic milliseconds.
 */
class StrikeTracker(
    private val maxStrikes: Int = 3,
    private val windowMs: Long = 10 * 60_000L,
    private val shortLockMs: Long = 30_000L,
    private val longLockMs: Long = 5 * 60_000L,
) {
    private val strikes = mutableMapOf<String, List<Long>>()
    private val lockedUntil = mutableMapOf<String, Long>()

    fun record(app: String, now: Long) {
        val recent = strikes[app].orEmpty().filter { now - it < windowMs } + now
        if (recent.size >= maxStrikes) {
            lockedUntil[app] = now + longLockMs
            strikes.remove(app)
        } else {
            lockedUntil[app] = now + shortLockMs
            strikes[app] = recent
        }
    }

    fun isLocked(app: String, now: Long): Boolean {
        val until = lockedUntil[app] ?: return false
        if (now < until) return true
        lockedUntil.remove(app)
        return false
    }
}
