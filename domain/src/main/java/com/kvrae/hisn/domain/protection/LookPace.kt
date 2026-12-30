package com.kvrae.hisn.domain.protection

/**
 * How long to wait for the next look if no app reports a change. A video often reports none, so the
 * looks follow each other closely as long as the picture moves. A page that is only being read costs
 * less battery.
 */
class LookPace {
    /** How often in a row the screen looked the same and no app reported a change. */
    private var quietLooks = 0
    private var isMoving = false

    val waitMs
        get() = when {
            isMoving -> MOVING_MS
            quietLooks < MAX_QUIET_LOOKS -> IDLE_MS
            else -> QUIET_MS
        }

    fun onReported() {
        quietLooks = 0
    }

    /** Call before each look. There may be nothing to see, such as on the home screen, and then nothing moves. */
    fun onStart() {
        isMoving = false
    }

    /** Call after each look at the screen. */
    fun onLooked(hasChanged: Boolean) {
        isMoving = hasChanged
        if (hasChanged) quietLooks = 0 else quietLooks++
    }

    companion object {
        /** The rest after a scan comes on top. */
        const val MOVING_MS = 200L
        const val IDLE_MS = 1_000L
        const val QUIET_MS = 2_000L
        const val MAX_QUIET_LOOKS = 10
    }
}
