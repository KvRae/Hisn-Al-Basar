package com.kvrae.faraj.detection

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

    companion object {
        fun from(output: FloatArray): Scores {
            require(output.size == 5) { "Expected 5 classes, got ${output.size}" }
            return Scores(output[0], output[1], output[2], output[3], output[4])
        }
    }
}

enum class Strictness(val explicitThreshold: Float, val sexyThreshold: Float) {
    RELAXED(0.85f, 0.95f),
    BALANCED(0.70f, 0.80f),
    STRICT(0.50f, 0.55f);

    fun blocks(scores: Scores): Boolean =
        scores.explicit >= explicitThreshold ||
            scores.sexy >= sexyThreshold ||
            // An image split between "porn" and "sexy" is unsafe even if neither wins alone.
            scores.explicit + scores.sexy >= sexyThreshold
}

data class Region(val left: Int, val top: Int, val right: Int, val bottom: Int)

/**
 * The model sees 224x224 pixels, so squashing a whole phone screen into it hides small pictures.
 * We scan the full frame, then overlapping squares along the long side, and optionally
 * half-size squares that catch thumbnails in grids.
 */
fun scanRegions(width: Int, height: Int, thorough: Boolean): List<Region> {
    require(width > 0 && height > 0)
    val short = minOf(width, height)
    return buildList {
        add(Region(0, 0, width, height))
        if (width != height) addAll(tiles(width, height, short))
        if (thorough && short >= 2) addAll(tiles(width, height, short / 2))
    }
}

private fun tiles(width: Int, height: Int, size: Int): List<Region> =
    offsets(height, size).flatMap { y ->
        offsets(width, size).map { x -> Region(x, y, x + size, y + size) }
    }

/** Evenly spaced start positions covering [length] completely with windows of [size]. */
private fun offsets(length: Int, size: Int): List<Int> {
    val count = (length + size - 1) / size
    if (count <= 1) return listOf(0)
    return List(count) { i -> ((length - size).toLong() * i / (count - 1)).toInt() }
}
