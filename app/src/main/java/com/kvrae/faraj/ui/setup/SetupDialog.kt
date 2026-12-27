package com.kvrae.faraj.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.faraj.R
import com.kvrae.faraj.domain.setup.SetupStep

/**
 * Shows one step at a time. Steps Android lets us check advance by themselves once granted.
 * Android can't tell us about autostart and battery settings, so the user confirms those.
 */
@Composable
fun SetupDialog(
    step: SetupStep,
    number: Int,
    total: Int,
    onOpen: () -> Unit,
    onConfirm: () -> Unit,
    onClose: () -> Unit,
) {
    var opened by rememberSaveable(step) { mutableStateOf(false) }
    val confirming = opened && step.confirmedByUser
    val open = {
        opened = true
        onOpen()
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(step.title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(R.string.setup_progress, number, total),
                    style = MaterialTheme.typography.labelLarge
                )
                LinearProgressIndicator(
                    progress = { (number - 1f) / total },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(step.body))
                if (confirming) Text(stringResource(R.string.setup_confirm_question))
            }
        },
        confirmButton = {
            if (confirming) Button(onConfirm) { Text(stringResource(R.string.setup_done)) }
            else Button(open) { Text(stringResource(step.action)) }
        },
        dismissButton = {
            if (confirming) TextButton(open) { Text(stringResource(R.string.setup_open_again)) }
            else TextButton(onClose) { Text(stringResource(R.string.setup_later)) }
        }
    )
}

private val SetupStep.title
    get() = when (this) {
        SetupStep.ACCESSIBILITY -> R.string.setup_accessibility_title
        SetupStep.SCREEN_CAPTURE -> R.string.setup_capture_title
        SetupStep.NOTIFICATIONS -> R.string.setup_notifications_title
        SetupStep.AUTOSTART -> R.string.setup_autostart_title
        SetupStep.BATTERY -> R.string.setup_battery_title
    }

private val SetupStep.body
    get() = when (this) {
        SetupStep.ACCESSIBILITY -> R.string.setup_accessibility_body
        SetupStep.SCREEN_CAPTURE -> R.string.capture_needed
        SetupStep.NOTIFICATIONS -> R.string.setup_notifications_body
        SetupStep.AUTOSTART -> R.string.setup_autostart_body
        SetupStep.BATTERY -> R.string.setup_battery_body
    }

private val SetupStep.action
    get() = if (this == SetupStep.SCREEN_CAPTURE || this == SetupStep.NOTIFICATIONS) R.string.allow_capture else R.string.open_settings
