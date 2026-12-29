package com.kvrae.hisn.data.detection

/**
 * Asks [opinionOn] each of [areas], the most suspicious first, until one [blocks]. Returns the worst opinion.
 * Something more urgent can be done in [pause], which comes between two questions. Whatever happens
 * there, all areas are judged.
 */
internal suspend fun <T> worstOpinion(
    areas: List<T>, blocks: (Float) -> Boolean, pause: suspend () -> Unit, opinionOn: suspend (T) -> Float
): Float {
    var worst = 0f
    for ((i, area) in areas.withIndex()) {
        if (i > 0) pause()
        worst = maxOf(worst, opinionOn(area))
        if (blocks(worst)) break
    }
    return worst
}
