package com.kvrae.faraj.ui.setup

import com.kvrae.faraj.R
import com.kvrae.faraj.domain.setup.SetupStep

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

/** Where to tap once the settings are open. Android's own questions need no directions. */
internal val SetupStep.how
    get() = when (this) {
        SetupStep.ACCESSIBILITY -> R.string.setup_accessibility_body
        SetupStep.AUTOSTART -> R.string.setup_autostart_body
        SetupStep.BATTERY -> R.string.setup_battery_body
        SetupStep.SCREEN_CAPTURE, SetupStep.NOTIFICATIONS -> null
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
