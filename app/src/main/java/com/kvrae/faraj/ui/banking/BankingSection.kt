package com.kvrae.faraj.ui.banking

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kvrae.faraj.R
import com.kvrae.faraj.capture.ProtectionService
import com.kvrae.faraj.data.apps.InstalledApp
import com.kvrae.faraj.data.apps.TrustedApps
import com.kvrae.faraj.domain.protection.BreakPolicy
import com.kvrae.faraj.domain.settings.Settings
import com.kvrae.faraj.setup.SetupScreens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date

@Composable
fun BankingSection(
    settings: Settings,
    now: Long,
    connected: Boolean,
    update: ((Settings) -> Settings) -> Unit,
) {
    val context = LocalContext.current
    var confirming by rememberSaveable { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf(false) }

    Column {
        Text(stringResource(R.string.banking), style = MaterialTheme.typography.titleMedium)
        if (!connected && BreakPolicy.isOnBreak(settings.breakUntil, now)) {
            val end = DateFormat.getTimeFormat(context).format(Date(settings.breakUntil))
            Text(stringResource(R.string.break_notification, end))
            Button({ SetupScreens.openAccessibility(context) }) {
                Text(stringResource(R.string.turn_back_on))
            }
        } else {
            val left = BreakPolicy.left(settings.breakStarts, now)
            OutlinedButton({ confirming = true }, enabled = connected && left > 0) {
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
                val start = System.currentTimeMillis()
                update {
                    it.copy(
                        breakStarts = BreakPolicy.recent(it.breakStarts, start) + start,
                        breakUntil = start + BreakPolicy.LENGTH_MS
                    )
                }
                ProtectionService.turnOff()
            }) { Text(stringResource(R.string.break_confirm)) }
        },
        dismissButton = {
            TextButton({ confirming = false }) { Text(stringResource(R.string.cancel)) }
        }
    )
    if (choosing) TrustedAppsDialog(settings, update) { choosing = false }
}

@Composable
private fun TrustedAppsDialog(
    settings: Settings,
    update: ((Settings) -> Settings) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val apps by produceState<List<InstalledApp>?>(null) {
        value = withContext(Dispatchers.IO) { TrustedApps.candidates(context) }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.trusted_title)) },
        text = {
            Column {
                Text(stringResource(R.string.trusted_explanation, TrustedApps.MAX))
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(apps.orEmpty(), key = { it.packageName }) { app ->
                        val chosen = app.packageName in settings.trustedApps
                        val enabled = chosen || settings.trustedApps.size < TrustedApps.MAX
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                                value = chosen, enabled = enabled, role = Role.Checkbox
                            ) { on ->
                                update {
                                    it.copy(
                                        trustedApps = if (on) it.trustedApps + app.packageName
                                        else it.trustedApps - app.packageName
                                    )
                                }
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(chosen, onCheckedChange = null, enabled = enabled)
                            Text(app.label, Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClose) { Text(stringResource(R.string.close)) } }
    )
}
