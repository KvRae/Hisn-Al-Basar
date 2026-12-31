package com.kvrae.hisn.ui.home

import com.kvrae.hisn.R
import com.kvrae.hisn.domain.detection.EngineState
import com.kvrae.hisn.domain.setup.SetupStep
import com.kvrae.hisn.ui.dashboard.DashboardState

/** The one answer the home screen gives. [open] is how far the doors stand open. */
enum class Status(val open: Float) {
    PROTECTED(1f), STARTING(.35f), ON_BREAK(.2f), SETUP_OPEN(0f), MODEL_MISSING(0f), OFF(0f)
}

/** [next] is the setup step that is still open, if any. */
fun DashboardState.status(next: SetupStep?): Status = when {
    !settings.enabled -> Status.OFF
    onBreak -> Status.ON_BREAK
    next?.required == true -> Status.SETUP_OPEN
    engine is EngineState.Failed -> Status.MODEL_MISSING
    engine == EngineState.Ready && serviceOn -> Status.PROTECTED
    else -> Status.STARTING
}

/**
 * What the button offers, if there is anything to do. While the strong lock [holds], Android's page about Hisn
 * would close again at once, so Hisn's own page before uninstalling takes its place.
 */
fun Status.fix(holds: Boolean): Int? = when (this) {
    Status.PROTECTED, Status.STARTING -> null
    Status.ON_BREAK -> R.string.turn_back_on
    Status.SETUP_OPEN -> R.string.setup_finish
    Status.MODEL_MISSING -> if (holds) R.string.leave_shortcut else R.string.app_info
    Status.OFF -> R.string.turn_on
}
