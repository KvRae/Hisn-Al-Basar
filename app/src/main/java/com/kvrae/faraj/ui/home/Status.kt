package com.kvrae.faraj.ui.home


import com.kvrae.faraj.domain.detection.EngineState
import com.kvrae.faraj.domain.setup.SetupStep
import com.kvrae.faraj.ui.dashboard.DashboardState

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
    engine is EngineState.Ready && serviceOn -> Status.PROTECTED
    else -> Status.STARTING
}
