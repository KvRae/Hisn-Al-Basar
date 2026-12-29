package com.kvrae.hisn.ui.permissions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.setup.SetupStep
import com.kvrae.hisn.setup.SetupScreens
import com.kvrae.hisn.ui.common.InfoRow
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.dashboard.DashboardState
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep

/** Everything Hisn may do, what stops without it, and a way to each switch. */
@Composable
fun PermissionsPage(
    state: DashboardState, steps: List<SetupStep>, canNotify: Boolean, sitesWanted: Boolean,
    onLeave: () -> Unit, onSites: () -> Unit,
) = Page(
    stringResource(R.string.permissions_title), stringResource(R.string.permissions_explanation)
) {
    val context = LocalContext.current
    Column {
        steps.forEach { step ->
            val confirmed = step.name in state.settings.confirmedSteps
            when (step) {
                SetupStep.ACCESSIBILITY -> Permission(
                    R.drawable.ic_eye, R.string.permission_screen, R.string.permission_screen_text,
                    state.serviceOn
                ) { SetupScreens.openAccessibility(context) }
                SetupStep.SCREEN_CAPTURE -> Permission(
                    R.drawable.ic_eye, R.string.setup_capture_title, R.string.permission_screen_text,
                    state.capturing
                )
                SetupStep.NOTIFICATIONS -> Permission(
                    R.drawable.ic_bell, R.string.permission_notify, R.string.permission_notify_text,
                    canNotify
                ) { SetupScreens.openNotifications(context) }
                SetupStep.AUTOSTART -> Permission(
                    R.drawable.ic_start, R.string.setup_autostart_title, R.string.permission_start_text,
                    confirmed, byWord = true
                ) { SetupScreens.openAutostart(context) }
                SetupStep.BATTERY -> Permission(
                    R.drawable.ic_battery, R.string.permission_battery, R.string.permission_battery_text,
                    confirmed, byWord = true
                ) { SetupScreens.openBattery(context) }
            }
        }
        Permission(
            R.drawable.ic_sites, R.string.permission_vpn, R.string.permission_vpn_text, sitesWanted,
            onClick = onSites
        )
    }
    Surface(shape = MaterialTheme.shapes.large, color = Deep, contentColor = Color.White) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(stringResource(R.string.never_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.never_text),
                style = MaterialTheme.typography.bodyMedium, color = OnDeep
            )
        }
    }
    TextButton(onLeave, Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.leave_shortcut), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** [byWord] marks switches Android won't tell us about, so we repeat what the user said. */
@Composable
private fun Permission(
    icon: Int, title: Int, text: Int, on: Boolean, byWord: Boolean = false,
    onClick: (() -> Unit)? = null,
) = InfoRow(
    icon, stringResource(title), stringResource(text),
    stringResource(
        when {
            !on && byWord -> R.string.unconfirmed
            !on -> R.string.off
            byWord -> R.string.confirmed
            else -> R.string.on
        }
    ),
    MaterialTheme.colorScheme.run { if (on) primary else onSurfaceVariant },
    if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)
)
