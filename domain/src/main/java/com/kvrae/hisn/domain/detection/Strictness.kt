package com.kvrae.hisn.domain.detection

/** How sure the second model must be, from 0 to 1, before a picture closes the app. */
enum class Strictness(private val limit: Float) {
    RELAXED(0.85f),
    BALANCED(0.80f),
    STRICT(0.70f);

    fun blocks(opinion: Float): Boolean = opinion >= limit

    companion object {
        /** The model rarely says more than 0.95, even about clear cases. */
        private const val CERTAIN = 0.90f

        /** Too little to close an app, but in a video the next frame may show more. */
        private const val WORRYING = 0.45f

        /**
         * Whether one look is enough. Half-drawn frames of an opening app can look unsafe, so a
         * less certain detection needs a second frame.
         */
        fun isCertain(opinion: Float): Boolean = opinion >= CERTAIN

        /** Whether to look again at once. */
        fun isWorrying(opinion: Float): Boolean = opinion >= WORRYING
    }
}
