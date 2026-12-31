package com.kvrae.hisn.domain.detection

/**
 * Whom to blur: the [target], with [small] also people too small to tell women from men, with [wide]
 * more of what is around them, and with [whole] all of the picture that they are in.
 */
data class BlurRule(val target: BlurTarget, val small: Boolean = false, val wide: Boolean = false, val whole: Boolean = false) {
    fun includes(person: Person) =
        if (small && person.woman == null) BlurTarget.EVERYONE.includes(person) else target.includes(person)

    /** What to cover of [person]. */
    fun areaOf(person: Person): Box = person.area.run {
        if (!wide) return this
        val more = minOf(width, height) * MORE
        Box(score, left - more, top - more, right + more, bottom + more)
    }

    private companion object {
        /** Part of the shorter side that is added all around. */
        const val MORE = 0.15f
    }
}
