package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region

/**
 * For phones on which we can't see behind our own patches. If the picture around a patch changes, what is behind
 * it has probably changed too, and the patch has to be lifted for a moment. A film changes all the time: lifting
 * it again and again would flicker, so all of it is covered instead. Times are monotonic milliseconds.
 */
class FilmWatch {
    enum class Answer { NOTHING, LIFT, COVER }

    private var liftedAt: Long? = null
    private var lookedAt = 0L
    private var patience = FIRST_LOOK_MS

    /** All of a film that shows someone, or null. */
    var film: Region? = null
        private set

    /**
     * Whether it is time to lift the patches and really look. What is behind them could be a film that has become
     * something else, and neither the blur nor the check for unsafe pictures would ever know.
     */
    fun isDue(now: Long) = now - lookedAt >= patience

    /** Nothing was covered at [now]. */
    fun onSawAll(now: Long) {
        lookedAt = now
        patience = FIRST_LOOK_MS
    }

    /** Something [changed] on a still page of [width] x [height], where [patches] cover people. */
    fun onChanged(changed: Region, patches: List<Region>, width: Int, height: Int, now: Long): Answer {
        val touched = patches.filter { it.overlaps(changed) }
        val short = minOf(width, height)
        val isPicture = changed.right - changed.left >= short / 2 && changed.bottom - changed.top >= short / 4
        if (touched.isEmpty() || !isPicture) return Answer.NOTHING
        if (liftedAt.let { it == null || now - it > FILM_MS }) return Answer.LIFT
        film = touched.fold(changed, Region::and)
        return Answer.COVER
    }

    /** [hasChanged] tells whether something else was behind the patches than the last time. */
    fun onLifted(now: Long, hasChanged: Boolean) {
        // A photo stays what it is, so whoever looks at it shouldn't see it flash up again and again.
        if (isDue(now)) patience =
            if (hasChanged) (patience * 3 / 2).coerceAtMost(LONGEST_FILM_MS) else (patience * 2).coerceAtMost(LONGEST_PHOTO_MS)
        lookedAt = now
        liftedAt = now
        film = null
    }

    /** The page moves on, and the film with it. */
    fun onMoved(now: Long) {
        film = null
        lookedAt = now
        patience = FIRST_LOOK_MS
    }

    fun forget() {
        onMoved(now = 0)
        liftedAt = null
    }

    companion object {
        /** Two changes within this time are a film. */
        const val FILM_MS = 10_000L
        const val FIRST_LOOK_MS = 2_000L
        const val LONGEST_FILM_MS = 6_000L
        const val LONGEST_PHOTO_MS = 30_000L
    }
}
