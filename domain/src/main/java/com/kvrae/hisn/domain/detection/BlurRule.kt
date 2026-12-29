package com.kvrae.hisn.domain.detection

/**
 * Whom to blur: the [target], with [small] also people too small to tell women from men, and with [wide]
 * more of what is around them.
 */
data class BlurRule(val target: BlurTarget, val small: Boolean = false, val wide: Boolean = false) {
    fun includes(person: Person) =
        if (small && person.woman == null) BlurTarget.EVERYONE.includes(person) else target.includes(person)

    /** What to cover of [person]. */
    fun areaOf(person: Person): Box = person.area.run {
        if (!wide) return this
        Box(score, left - width * MORE, top - height * MORE, right + width * MORE, bottom + height * MORE)
    }

    private companion object {
        /** Part of the size that is added on each side. */
        const val MORE = 0.12f
    }
}
