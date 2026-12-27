package com.kvrae.faraj.domain.setup

/** [confirmedByUser] marks settings that Android doesn't let us read. */
enum class SetupStep(val required: Boolean, val confirmedByUser: Boolean) {
    ACCESSIBILITY(required = true, confirmedByUser = false),
    SCREEN_CAPTURE(required = true, confirmedByUser = false),
    NOTIFICATIONS(required = false, confirmedByUser = false),
    AUTOSTART(required = false, confirmedByUser = true),
    BATTERY(required = false, confirmedByUser = true),
}

/** The steps this phone needs, in the order they are shown. */
fun stepsFor(needsCapture: Boolean, xiaomi: Boolean): List<SetupStep> = buildList {
    add(SetupStep.ACCESSIBILITY)
    if (needsCapture) add(SetupStep.SCREEN_CAPTURE)
    add(SetupStep.NOTIFICATIONS)
    if (xiaomi) add(SetupStep.AUTOSTART)
    add(SetupStep.BATTERY)
}
