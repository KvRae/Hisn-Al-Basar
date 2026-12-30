package com.kvrae.hisn.ui

import com.kvrae.hisn.R

/** The three tabs come first; the other places open from Home and lead back to it. */
enum class Place(val icon: Int = 0, val label: Int = 0) {
    HOME(R.drawable.ic_home, R.string.tab_home),
    ACTIVITY(R.drawable.ic_activity, R.string.tab_activity),
    PERMISSIONS(R.drawable.ic_permissions, R.string.tab_permissions),
    STRICTNESS, PEOPLE, BLUR_LOOK, SITES, BANKING, WAIT, WAITING, STOP, DUA, SITES_OFF, ABOUT, LICENCES;

    /** Where "back" leads. */
    val parent get() = when (this) {
        BLUR_LOOK -> PEOPLE
        else -> HOME
    }

    /** These pages are dark up to the status bar. */
    val isDark get() = this == HOME || isCalm
    val isCalm get() = this in setOf(WAITING, STOP, DUA, SITES_OFF)

    val isTab get() = icon != 0

    private val depth: Int get() = if (isTab) 0 else 1 + parent.depth

    /** Whether the way from [other] leads forwards: deeper, or to a later tab. */
    fun isAhead(other: Place) = if (depth == other.depth) ordinal > other.ordinal else depth > other.depth
}
