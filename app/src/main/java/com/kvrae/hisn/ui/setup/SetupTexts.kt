package com.kvrae.hisn.ui.setup

import com.kvrae.hisn.R
import com.kvrae.hisn.domain.setup.SetupStep
import com.kvrae.hisn.setup.isSamsung

internal val SetupStep.title
    get() = when (this) {
        SetupStep.ACCESSIBILITY -> R.string.setup_accessibility_title
        SetupStep.SCREEN_CAPTURE -> R.string.setup_capture_title
        SetupStep.NOTIFICATIONS -> R.string.setup_notifications_title
        SetupStep.AUTOSTART -> R.string.setup_autostart_title
        SetupStep.BATTERY -> R.string.setup_battery_title
    }

internal val SetupStep.why
    get() = when (this) {
        SetupStep.ACCESSIBILITY -> R.string.setup_accessibility_why
        SetupStep.SCREEN_CAPTURE -> R.string.capture_needed
        SetupStep.NOTIFICATIONS -> R.string.setup_notifications_body
        SetupStep.AUTOSTART -> R.string.setup_autostart_why
        SetupStep.BATTERY -> R.string.setup_battery_why
    }

/** Where to tap once the settings are open. Android's own questions and the numbered picture need no directions. */
internal val SetupStep.how
    get() = when (this) {
        SetupStep.AUTOSTART -> R.string.setup_autostart_body
        SetupStep.BATTERY -> if (isSamsung) R.string.setup_battery_body_samsung else R.string.setup_battery_body
        SetupStep.ACCESSIBILITY, SetupStep.SCREEN_CAPTURE, SetupStep.NOTIFICATIONS -> null
    }

/** Prepares for a system message that sounds alarming. */
internal val SetupStep.warning
    get() = when (this) {
        SetupStep.ACCESSIBILITY -> R.string.setup_accessibility_warning
        SetupStep.SCREEN_CAPTURE -> R.string.setup_capture_warning
        else -> null
    }

internal val SetupStep.action
    get() = when (this) {
        SetupStep.SCREEN_CAPTURE, SetupStep.NOTIFICATIONS -> R.string.allow_capture
        else -> R.string.open_settings
    }
