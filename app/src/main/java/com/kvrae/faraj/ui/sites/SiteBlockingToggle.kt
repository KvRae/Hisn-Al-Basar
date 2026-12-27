package com.kvrae.faraj.ui.sites

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.faraj.R
import com.kvrae.faraj.sites.SiteBlocking
import com.kvrae.faraj.sites.SiteBlockingState
import com.kvrae.faraj.ui.common.ToggleRow

/** Consent, then Android's VPN question, then on. */
@Composable
fun SiteBlockingToggle() {
    val context = LocalContext.current
    val state by SiteBlocking.state.collectAsStateWithLifecycle()
    var wanted by remember { mutableStateOf(SiteBlocking.isEnabled(context)) }
    var asking by rememberSaveable { mutableStateOf(false) }

    fun enable() {
        SiteBlocking.enable(context)
        wanted = true
    }

    val permission = rememberLauncherForActivityResult(StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) enable()
    }
    val requestAndEnable = {
        val intent = SiteBlocking.permissionIntent(context)
        if (intent == null) enable() else permission.launch(intent)
    }

    if (asking) AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text(stringResource(R.string.sites_consent_title)) },
        text = {
            Text(
                stringResource(R.string.sites_consent_body),
                Modifier.verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            Button({ asking = false; requestAndEnable() }) { Text(stringResource(R.string.accept)) }
        },
        dismissButton = {
            TextButton({ asking = false }) { Text(stringResource(R.string.decline)) }
        }
    )

    Column {
        ToggleRow(stringResource(R.string.sites), wanted) { on ->
            if (on) asking = true
            else {
                SiteBlocking.disable(context)
                wanted = false
            }
        }
        val problem = when {
            !wanted -> null
            state == SiteBlockingState.OFF -> R.string.sites_stopped
            SiteBlocking.isBypassedByPrivateDns(context) -> R.string.sites_private_dns
            state == SiteBlockingState.UNREACHABLE -> R.string.sites_unreachable
            else -> null
        }
        if (problem != null) Text(stringResource(problem), color = MaterialTheme.colorScheme.error)
        if (wanted && state == SiteBlockingState.OFF) {
            Button(requestAndEnable) { Text(stringResource(R.string.sites_turn_on)) }
        }
    }
}
