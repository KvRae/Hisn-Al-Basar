package com.kvrae.hisn.domain.detection

/**
 * How little is left of people. The shorter side of a patch keeps only [cells] colours, whatever its size.
 * While a page can't be followed, the whole screen is blurred by [veilDp] instead: less, so that it can
 * still be read. There is nothing below the lightest one: with 8
 * colours, too much of a body could be made out.
 */
enum class BlurStrength(val cells: Int, val veilDp: Int) {
    LIGHT(6, 8), MEDIUM(4, 8), STRONG(2, 12), FULL(1, 16)
}
