package com.kvrae.faraj.ui.banking

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.kvrae.faraj.R
import com.kvrae.faraj.data.apps.TrustedApps
import com.kvrae.faraj.domain.protection.BreakPolicy
import com.kvrae.faraj.domain.settings.Settings
import com.kvrae.faraj.setup.SetupScreens
import com.kvrae.faraj.ui.dashboard.DashboardState
import java.util.Date

@Composable
fun BankingSection(
    state: DashboardState,
    onStartBreak: () -> Unit,
    update: ((Settings) -> Settings) -> Unit,
) {
    val settings = state.settings
    val context = LocalContext.current
    var confirming by rememberSaveable { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf(false) }

    Column {
        Text(stringResource(R.string.banking), style = MaterialTheme.typography.titleMedium)
        if (state.onBreak) {
            val end = DateFormat.getTimeFormat(context).format(Date(settings.breakUntil))
            Text(stringResource(R.string.break_notification, end))
            Button({ SetupScreens.openAccessibility(context) }) {
                Text(stringResource(R.string.turn_back_on))
            }
        } else {
            val left = BreakPolicy.left(settings.breakStarts, state.now)
            OutlinedButton({ confirming = true }, enabled = state.serviceOn && left > 0) {
                Text(pluralStringResource(R.plurals.break_start, left, left))
            }
        }
        OutlinedButton({ choosing = true }) {
            Text(stringResource(R.string.trusted_apps, settings.trustedApps.size, TrustedApps.MAX))
        }
    }

    if (confirming) AlertDialog(
        onDismissRequest = { confirming = false },
        title = { Text(stringResource(R.string.break_title)) },
        text = { Text(stringResource(R.string.break_explanation)) },
        confirmButton = {
            Button({
                confirming = false
                onStartBreak()
            }) { Text(stringResource(R.string.break_confirm)) }
        },
        dismissButton = {
            TextButton({ confirming = false }) { Text(stringResource(R.string.cancel)) }
        }
    )
    if (choosing) TrustedAppsDialog(settings, update) { choosing = false }
}
