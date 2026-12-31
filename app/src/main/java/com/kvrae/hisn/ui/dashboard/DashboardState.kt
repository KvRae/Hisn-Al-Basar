package com.kvrae.hisn.ui.dashboard

import com.kvrae.hisn.domain.detection.EngineState
import com.kvrae.hisn.domain.protection.BreakPolicy
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.setup.PhoneSettings
import com.kvrae.hisn.domain.setup.SetupStep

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
    fun nextStep(steps: List<SetupStep>, phone: PhoneSettings): SetupStep? =
        steps.firstOrNull { isOpen(it, phone) }.takeUnless { onBreak }

    fun isOpen(step: SetupStep, phone: PhoneSettings) = when (step) {
        SetupStep.ACCESSIBILITY -> !serviceOn
        SetupStep.SCREEN_CAPTURE -> !capturing
        SetupStep.NOTIFICATIONS -> !phone.notifications
        SetupStep.AUTOSTART -> !phone.startsWithPhone(settings.confirmedSteps)
        SetupStep.BATTERY -> !phone.battery
    }
}
