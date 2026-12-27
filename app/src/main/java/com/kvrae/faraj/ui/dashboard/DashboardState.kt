package com.kvrae.faraj.ui.dashboard

import com.kvrae.faraj.domain.detection.EngineState
import com.kvrae.faraj.domain.protection.BreakPolicy
import com.kvrae.faraj.domain.settings.Settings
import com.kvrae.faraj.domain.setup.SetupStep

/** Everything the dashboard shows, apart from the scan log. */
data class DashboardState(
    val settings: Settings,
    val serviceOn: Boolean,
    val capturing: Boolean,
    val engine: EngineState,
    val now: Long,
) {
    val onBreak get() = !serviceOn && BreakPolicy.isOnBreak(settings.breakUntil, now)

    /** The first setup step that is still open. Nothing is asked during a banking break. */
    fun nextStep(steps: List<SetupStep>, canNotify: Boolean): SetupStep? = steps.firstOrNull { step ->
        when (step) {
            SetupStep.ACCESSIBILITY -> !serviceOn
            SetupStep.SCREEN_CAPTURE -> !capturing
            SetupStep.NOTIFICATIONS -> !canNotify
            else -> step.name !in settings.confirmedSteps
        }
    }.takeUnless { onBreak }
}
