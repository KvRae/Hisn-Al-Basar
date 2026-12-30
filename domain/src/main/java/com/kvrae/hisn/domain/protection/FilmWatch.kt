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
    private var coveredAt = 0L
    private var patience = LOOK_AGAIN_MS

    /** All of a film that shows someone, or null. */
    var film: Region? = null
        private set

    /** After this long, someone may have left the film. */
    fun isDue(now: Long) = film != null && now - coveredAt >= patience

    /** Something [changed] on a still page of [width] x [height], where [patches] cover people. */
    fun onChanged(changed: Region, patches: List<Region>, width: Int, height: Int, now: Long): Answer {
        val touched = patches.filter { it.overlaps(changed) }
        val short = minOf(width, height)
        val isPicture = changed.right - changed.left >= short / 2 && changed.bottom - changed.top >= short / 4
        if (touched.isEmpty() || !isPicture) return Answer.NOTHING
        if (liftedAt.let { it == null || now - it > FILM_MS }) return Answer.LIFT
        film = touched.fold(changed, Region::and)
        coveredAt = now
        return Answer.COVER
    }

    fun onLifted(now: Long) {
        // Whoever watches a long film shouldn't see them again and again.
        if (isDue(now)) patience = minOf(patience * 2, LONGEST_MS)
        liftedAt = now
        film = null
    }

    /** The page moves on, and the film with it. */
    fun onMoved() {
        film = null
        patience = LOOK_AGAIN_MS
    }

    fun forget() {
        onMoved()
        liftedAt = null
    }

    companion object {
        /** Two changes within this time are a film. */
        const val FILM_MS = 10_000L
        const val LOOK_AGAIN_MS = 8_000L
        const val LONGEST_MS = 30_000L
    }
}
