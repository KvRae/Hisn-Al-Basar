package com.kvrae.hisn.domain.detection

/** Class probabilities, in the order the model outputs them. */
data class Scores(
    val drawings: Float,
    val hentai: Float,
    val neutral: Float,
    val porn: Float,
    val sexy: Float,
) {
    /** Nudity and sexual acts, real or drawn. */
    val explicit get() = porn + hentai

    /** Pictures are often split between "porn" and "sexy". */
    val suspicion get() = explicit + sexy

    /** Worth a closer look, but no reason to close an app: a third of ordinary people get this far. */
    val isSuspicious get() = explicit >= 0.50f || suspicion >= 0.55f

    companion object {
        fun from(output: FloatArray): Scores {
            require(output.size == 5) { "Expected 5 classes, got ${output.size}" }
            return Scores(output[0], output[1], output[2], output[3], output[4])
        }
    }
}
