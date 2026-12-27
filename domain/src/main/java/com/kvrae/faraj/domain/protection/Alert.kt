package com.kvrae.faraj.domain.protection

enum class Alert { NONE, ON_BREAK, STOPPED }

fun alertFor(wanted: Boolean, serviceOn: Boolean, breakUntil: Long, now: Long): Alert = when {
    !wanted || serviceOn -> Alert.NONE
    BreakPolicy.isOnBreak(breakUntil, now) -> Alert.ON_BREAK
    else -> Alert.STOPPED
}
