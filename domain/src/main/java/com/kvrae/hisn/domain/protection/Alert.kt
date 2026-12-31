package com.kvrae.hisn.domain.protection

/** [STUCK] means that Android lists Hisn as switched on, but doesn't run it. */
enum class Alert { NONE, ON_BREAK, STOPPED, STUCK, MODEL_MISSING }

fun alertFor(
    wanted: Boolean, serviceOn: Boolean, isStuck: Boolean, modelFailed: Boolean, breakUntil: Long, now: Long
): Alert = when {
    !wanted -> Alert.NONE
    serviceOn && isStuck -> Alert.STUCK
    serviceOn -> if (modelFailed) Alert.MODEL_MISSING else Alert.NONE
    BreakPolicy.isOnBreak(breakUntil, now) -> Alert.ON_BREAK
    else -> Alert.STOPPED
}

/**
 * Notices a service that Android lists but doesn't run. Starting takes a moment, after a restart or when a
 * phone cleaner has ended Hisn, so only a second look some time later counts. Times are monotonic milliseconds.
 */
class StuckWatch {
    private var since: Long? = null

    /** Whether to look again after [PATIENCE_MS]. */
    val isDoubtful get() = since != null

    fun isStuck(serviceOn: Boolean, isRunning: Boolean, now: Long): Boolean {
        if (!serviceOn || isRunning) {
            since = null
            return false
        }
        val start = since ?: now.also { since = it }
        return now - start >= PATIENCE_MS
    }

    companion object {
        const val PATIENCE_MS = 30_000L
    }
}
