package com.kvrae.hisn.ui.sites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.setup.SetupScreens
import com.kvrae.hisn.ui.common.LockNote
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.Note
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Point
import com.kvrae.hisn.ui.theme.Deep

/**
 * Shows the way of a site's name before asking for consent, so nobody has to guess what a VPN sees. While
 * [locked], blocking can be turned on, but not off.
 */
@Composable
fun SitesPage(sites: SiteBlockingControl, locked: Boolean, onTurnOff: () -> Unit, onBack: () -> Unit) = Page(
    stringResource(R.string.sites_title), stringResource(R.string.sites_explanation), onBack = onBack
) {
    sites.problem?.let { Note(stringResource(it), problem = true) }
    if (sites.stopped) MainButton(stringResource(R.string.sites_turn_on), onClick = sites.turnOn)
    if (sites.works) Note(stringResource(R.string.sites_working))

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Stop(stringResource(R.string.sites_step_phone), stringResource(R.string.sites_step_phone_text))
        Text("↓", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Stop(
            stringResource(R.string.sites_step_hisn), stringResource(R.string.sites_step_hisn_text),
            ours = true
        )
        Text("↓", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Stop(stringResource(R.string.sites_step_filter), stringResource(R.string.sites_step_filter_text))
    }
    Point(stringResource(R.string.sites_private))
    Point(stringResource(R.string.sites_safe_search))
    Point(stringResource(R.string.sites_one_vpn), good = false)

    if (sites.wanted) {
        val context = LocalContext.current
        Text(stringResource(R.string.sites_always_on), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton({ SetupScreens.openVpn(context) }, Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.sites_open_vpn))
        }
    }
    if (!sites.wanted) {
        Text(
            stringResource(R.string.sites_next),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        MainButton(stringResource(R.string.sites_accept), onClick = sites.turnOn)
    } else if (locked) LockNote(true)
    else OutlinedButton(onTurnOff, Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.sites_turn_off))
    }
}

@Composable
private fun Stop(title: String, text: String, ours: Boolean = false) = Surface(
    Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = if (ours) Deep else MaterialTheme.colorScheme.surfaceVariant,
    contentColor = if (ours) Color.White else MaterialTheme.colorScheme.onSurface
) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}
