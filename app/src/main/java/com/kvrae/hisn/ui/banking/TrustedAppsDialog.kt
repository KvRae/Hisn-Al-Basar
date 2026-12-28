package com.kvrae.hisn.ui.banking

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.data.apps.InstalledApp
import com.kvrae.hisn.data.apps.TrustedApps
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.Choice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lets the user pick the few apps that are never scanned. */
@Composable
fun TrustedAppsDialog(
    settings: Settings,
    update: ((Settings) -> Settings) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val apps by produceState<List<InstalledApp>?>(null) {
        value = withContext(Dispatchers.IO) { TrustedApps.candidates(context) }
    }
    val waiting = settings.waiting.count { it.choice == Choice.TRUSTED_APP }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.trusted_title)) },
        text = {
            Column {
                Text(stringResource(R.string.trusted_explanation, TrustedApps.MAX))
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(apps.orEmpty(), key = { it.packageName }) { app ->
                        val chosen = app.packageName in settings.trustedApps
                        val enabled = chosen || settings.trustedApps.size + waiting < TrustedApps.MAX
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
