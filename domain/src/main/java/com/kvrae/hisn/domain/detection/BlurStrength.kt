package com.kvrae.hisn.domain.detection

/**
 * How little is left of people. The shorter side of a patch keeps only [cells] colours, whatever its size.
 * While a page can't be followed, the whole screen is blurred by [veilDp] instead: less, so that it can
 * still be read. Even the lightest one hides faces and bodies, and there is nothing below it.
 */
enum class BlurStrength(val cells: Int, val veilDp: Int) {
    LIGHT(8, 8), MEDIUM(6, 8), STRONG(3, 12), FULL(1, 16)
}
