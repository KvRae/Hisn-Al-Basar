package com.kvrae.hisn.domain.setup

enum class SetupStep(val required: Boolean) {
    ACCESSIBILITY(required = true),
    SCREEN_CAPTURE(required = true),
    NOTIFICATIONS(required = false),
    AUTOSTART(required = false),
    BATTERY(required = false),
}

/** The steps this phone needs, in the order they are shown. */
fun stepsFor(needsCapture: Boolean, xiaomi: Boolean): List<SetupStep> = buildList {
    add(SetupStep.ACCESSIBILITY)
    if (needsCapture) add(SetupStep.SCREEN_CAPTURE)
    add(SetupStep.NOTIFICATIONS)
    if (xiaomi) add(SetupStep.AUTOSTART)
    add(SetupStep.BATTERY)
}
