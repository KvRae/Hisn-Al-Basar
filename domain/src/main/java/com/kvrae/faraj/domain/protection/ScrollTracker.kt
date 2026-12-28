package com.kvrae.faraj.domain.protection

/** Knows whether a page was still moving when a picture of it was taken. Times are monotonic. */
class ScrollTracker(private val settleMs: Long = SETTLE_MS) {
    private var lastScroll: Long? = null

    fun onScroll(now: Long) {
        lastScroll = now
    }

    /** False for a frame taken too soon after a scroll, or before one that came later. */
    fun isStill(capturedAt: Long): Boolean = lastScroll?.let { capturedAt >= it + settleMs } ?: true

    /** True if the page moved after [lastLook], but is still again. */
    fun hasStoppedSince(lastLook: Long, now: Long): Boolean = !isStill(lastLook) && isStill(now)

    companion object {
        /** Scroll events arrive up to 100 ms late and 100 ms apart. */
        const val SETTLE_MS = 200L
    }
}
