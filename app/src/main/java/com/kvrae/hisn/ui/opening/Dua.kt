package com.kvrae.hisn.ui.opening

import com.kvrae.hisn.R

/** The prayers for chastity, one of which follows when site blocking is turned on. Each source was looked up; [GENERAL] isn't from the Quran or a hadith. */
enum class Dua(val text: Int, val source: Int) {
    GUIDANCE(R.string.dua_guidance, R.string.dua_guidance_source),
    PURE_HEART(R.string.dua_pure_heart, R.string.dua_pure_heart_source),
    REFUGE(R.string.dua_refuge, R.string.dua_refuge_source),
    COVERING(R.string.dua_covering, R.string.dua_covering_source),
    MERCY(R.string.dua_mercy, R.string.dua_mercy_source),
    FIRMNESS(R.string.dua_firmness, R.string.dua_firmness_source),
    GENERAL(R.string.dua_general, R.string.dua_general_source),
}
