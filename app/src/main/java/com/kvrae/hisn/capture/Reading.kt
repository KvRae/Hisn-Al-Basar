package com.kvrae.hisn.capture

/** What the words on the screen say: it [hasLabel] of adult content, or shows a page of a [blockedSite]. */
data class Reading(val hasLabel: Boolean, val blockedSite: Boolean)
