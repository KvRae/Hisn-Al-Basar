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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.channel.strongLock
import com.kvrae.hisn.domain.setup.PhoneSettings
import com.kvrae.hisn.domain.setup.SetupStep
import com.kvrae.hisn.setup.SetupScreens
import com.kvrae.hisn.ui.common.InfoRow
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Tiles
import com.kvrae.hisn.ui.common.WallTiles
import com.kvrae.hisn.ui.common.tiled
import com.kvrae.hisn.ui.dashboard.DashboardState
import com.kvrae.hisn.ui.sites.SiteBlockingControl
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep
import kotlinx.coroutines.delay

/** Everything Hisn may do, what stops without it, and a way to each switch. */
@Composable
fun PermissionsPage(
    state: DashboardState, steps: List<SetupStep>, phone: PhoneSettings, sites: SiteBlockingControl,
    onLeave: () -> Unit, onLicences: () -> Unit, onSites: () -> Unit,
) = Page(
    stringResource(R.string.permissions_title), stringResource(R.string.permissions_explanation)
) {
    val context = LocalContext.current
    // On a plain ground: small letters are hard to read over the pattern.
    Surface(
        shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) { Column(Modifier.padding(vertical = 4.dp)) {
        steps.forEach { step ->
            when (step) {
                SetupStep.ACCESSIBILITY -> Permission(
                    R.drawable.ic_eye, R.string.permission_screen, R.string.permission_screen_text,
                    if (phone.accessibility && !state.serviceOn) startingOrStuck() else onOff(state.serviceOn)
                ) { SetupScreens.openAccessibility(context) }
                SetupStep.SCREEN_CAPTURE -> Permission(
                    R.drawable.ic_eye, R.string.setup_capture_title, R.string.permission_screen_text,
                    onOff(state.capturing)
                )
                SetupStep.NOTIFICATIONS -> Permission(
                    R.drawable.ic_bell, R.string.permission_notify, R.string.permission_notify_text,
                    onOff(phone.notifications)
                ) { SetupScreens.openNotifications(context) }
                SetupStep.AUTOSTART -> Permission(
                    R.drawable.ic_start, R.string.setup_autostart_title, R.string.permission_start_text,
                    when {
                        !phone.needsWord(step) -> onOff(phone.autostart == true)
                        phone.startsWithPhone(state.settings.confirmedSteps) -> R.string.confirmed
                        else -> R.string.unconfirmed
                    }
                ) { SetupScreens.openAutostart(context) }
                SetupStep.BATTERY -> Permission(
                    R.drawable.ic_battery, R.string.permission_battery, R.string.permission_battery_text,
                    onOff(phone.battery)
                ) { SetupScreens.openBattery(context) }
            }
        }
        Permission(
            R.drawable.ic_sites, R.string.permission_vpn, R.string.permission_vpn_text,
            if (sites.problem != null) R.string.not_working else onOff(sites.works),
            onClick = onSites
        )
        strongLock.Entry(state.settings)
    } }
    Surface(shape = MaterialTheme.shapes.large, color = Deep, contentColor = Color.White) {
        Column(
            Modifier.fillMaxWidth().tiled(Tiles.ZELLIJ, WallTiles).padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)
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
    AboutLinks(onLicences)
}

private fun onOff(on: Boolean) = if (on) R.string.on else R.string.off

/** Android connects the service a moment after it was allowed. If it doesn't, something is wrong. */
@Composable
private fun startingOrStuck(): Int {
    val text by produceState(R.string.status_starting) {
        delay(STARTING_MS)
        value = R.string.not_working
    }
    return text
}

/** [state] is a text about what is the case now. */
@Composable
private fun Permission(icon: Int, title: Int, text: Int, state: Int, onClick: (() -> Unit)? = null) = InfoRow(
    icon, stringResource(title), stringResource(text), stringResource(state),
    MaterialTheme.colorScheme.run {
        when (state) {
            R.string.on, R.string.confirmed -> primary
            R.string.not_working -> error
            else -> onSurfaceVariant
        }
    },
    (if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)).padding(horizontal = 16.dp),
    opens = onClick != null
)

private const val STARTING_MS = 5_000L
