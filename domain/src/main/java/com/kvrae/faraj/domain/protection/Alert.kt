package com.kvrae.faraj.domain.protection

enum class Alert { NONE, ON_BREAK, STOPPED, MODEL_MISSING }

fun alertFor(
    wanted: Boolean, serviceOn: Boolean, modelFailed: Boolean, breakUntil: Long, now: Long
): Alert = when {
    !wanted -> Alert.NONE
    serviceOn -> if (modelFailed) Alert.MODEL_MISSING else Alert.NONE
    BreakPolicy.isOnBreak(breakUntil, now) -> Alert.ON_BREAK
    else -> Alert.STOPPED
}
