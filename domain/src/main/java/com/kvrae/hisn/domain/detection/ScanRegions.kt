package com.kvrae.hisn.domain.detection

data class Region(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    fun overlaps(other: Region) =
        left < other.right && other.left < right && top < other.bottom && other.top < bottom

    val size get() = (right - left).toLong() * (bottom - top)

    infix fun and(other: Region) =
        Region(minOf(left, other.left), minOf(top, other.top), maxOf(right, other.right), maxOf(bottom, other.bottom))

    /** The part inside [other], or null if there is none. */
    fun within(other: Region): Region? = if (!overlaps(other)) null else Region(
        maxOf(left, other.left), maxOf(top, other.top), minOf(right, other.right), minOf(bottom, other.bottom)
    )
}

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

/**
 * [changed], if it may be a picture or video of its own on a [width] x [height] screen. Scanned
 * without the page around it, a video is easier to judge.
 */
fun movingPicture(changed: Region, width: Int, height: Int): Region? {
    val short = minOf(width, height)
    val isLarge = changed.right - changed.left >= short / 2 && changed.bottom - changed.top >= short / 4
    return changed.takeIf { isLarge && it != Region(0, 0, width, height) }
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
