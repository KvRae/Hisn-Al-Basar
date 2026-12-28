package com.kvrae.faraj.domain.detection

/** How sure the model must be before a picture is blocked. */
enum class Strictness(val explicitThreshold: Float, val sexyThreshold: Float) {
    RELAXED(0.85f, 0.95f),
    BALANCED(0.70f, 0.80f),
    STRICT(0.50f, 0.55f);

    fun blocks(scores: Scores): Boolean =
        scores.explicit >= explicitThreshold ||
            scores.sexy >= sexyThreshold ||
            // An image split between "porn" and "sexy" is unsafe even if neither wins alone.
            scores.explicit + scores.sexy >= sexyThreshold

    companion object {
        /**
         * Whether one look is enough. Half-drawn frames of an opening app can score just over the
         * stricter limits, so a less certain detection needs a second frame.
         */
        fun isCertain(scores: Scores): Boolean = RELAXED.blocks(scores)
    }
}
