package com.kvrae.faraj.ui

import com.kvrae.faraj.R

/** The three tabs come first; the other places open from Home and lead back to it. */
enum class Place(val icon: Int = 0, val label: Int = 0) {
    HOME(R.drawable.ic_home, R.string.tab_home),
    ACTIVITY(R.drawable.ic_activity, R.string.tab_activity),
    PERMISSIONS(R.drawable.ic_permissions, R.string.tab_permissions),
    STRICTNESS, PEOPLE, SITES, BANKING;

    val isTab get() = icon != 0
}
