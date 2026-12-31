package com.kvrae.hisn.ui.strength

import com.kvrae.hisn.R
import com.kvrae.hisn.channel.strongLock
import com.kvrae.hisn.domain.setup.Layer
import com.kvrae.hisn.domain.setup.Stage

internal val Layer.icon
    get() = when (this) {
        Layer.SCREEN -> R.drawable.ic_eye
        Layer.WARNING -> R.drawable.ic_bell
        Layer.BATTERY -> R.drawable.ic_battery
        Layer.START -> R.drawable.ic_start
        Layer.PEOPLE -> R.drawable.ic_people
        Layer.WAIT, Layer.LOCK -> R.drawable.ic_lock
    }

internal val Layer.title
    get() = when (this) {
        Layer.SCREEN -> R.string.permission_screen
        Layer.WARNING -> R.string.setup_notifications_title
        Layer.BATTERY -> R.string.setup_battery_title
        Layer.START -> R.string.setup_autostart_title
        Layer.PEOPLE -> R.string.blur_people
        Layer.WAIT -> R.string.wait
        Layer.LOCK -> strongLock.layer?.title ?: R.string.wait
    }

internal val Layer.why
    get() = when (this) {
        Layer.SCREEN -> R.string.permission_screen_text
        Layer.WARNING -> R.string.layer_warning
        Layer.BATTERY -> R.string.layer_battery
        Layer.START -> R.string.layer_start
        Layer.PEOPLE -> R.string.layer_people
        Layer.WAIT -> R.string.layer_wait
        Layer.LOCK -> strongLock.layer?.why ?: R.string.layer_wait
    }

internal val Stage.text
    get() = when (this) {
        Stage.NONE -> R.string.status_not_protected
        Stage.BEGINNING -> R.string.stage_beginning
        Stage.GROWING -> R.string.stage_growing
        Stage.STRONG -> R.string.stage_strong
        Stage.FULL -> R.string.stage_full
    }
