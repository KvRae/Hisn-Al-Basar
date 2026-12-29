package com.kvrae.hisn.ui.opening

/**
 * What of the logo is to be seen at one moment of its drawing, from 0 to 1 each. The walls rise
 * while the pen draws the first word and, a little later, the second one. The ink follows before the pen is done, and the dots
 * come last, because they are the light of the logo: the two of the name, then the gate.
 */
data class LogoTiming(val walls: Float, val pen: List<Float>, val ink: Float, val dots: List<Float>) {
    companion object {
        const val DURATION_MS = 2_100

        fun at(done: Float) = LogoTiming(
            walls = soft(part(done, 0f, .7f)),
            pen = listOf(soft(part(done, 0f, .56f)), soft(part(done, .12f, .64f))),
            ink = soft(part(done, .46f, .86f)),
            dots = listOf(soft(part(done, .7f, .88f)), soft(part(done, .76f, .94f)), soft(part(done, .82f, 1f))),
        )

        /** A loop inside a letter waits until the pen gets there, instead of floating alone. */
        fun inTurn(pen: Float, wait: Float) = part(pen, wait, 1f)

        /** How much of the time between [from] and [to] has passed. */
        private fun part(done: Float, from: Float, to: Float) = ((done - from) / (to - from)).coerceIn(0f, 1f)

        /** Starts and ends slowly, as a hand does. */
        private fun soft(x: Float) = x * x * (3 - 2 * x)
    }
}
