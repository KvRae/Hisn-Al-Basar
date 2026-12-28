package com.kvrae.hisn.ui.sites

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.hisn.R
import com.kvrae.hisn.sites.SiteBlocking
import com.kvrae.hisn.sites.SiteBlockingState

/** [problem] is a text about why sites aren't blocked although the user wants it. */
class SiteBlockingControl(
    val wanted: Boolean, val stopped: Boolean, val problem: Int?,
    val turnOn: () -> Unit, val turnOff: () -> Unit,
) {
    val works get() = wanted && problem == null
}

/**
 * Turning on asks Android's VPN question first, if it hasn't been answered yet. [waits] says that
 * turning off is already waiting; [askToTurnOff] returns true if it may happen at once.
 * [onTurnedOn] follows once the user has turned it on and Android agreed.
 */
@Composable
fun rememberSiteBlocking(
    waits: Boolean, onTurnedOn: () -> Unit, askToTurnOff: () -> Boolean
): SiteBlockingControl {
    val context = LocalContext.current
    val state by SiteBlocking.state.collectAsStateWithLifecycle()
    var wanted by remember(waits) { mutableStateOf(SiteBlocking.isEnabled(context)) }
    fun enable() {
        SiteBlocking.enable(context)
        wanted = true
        onTurnedOn()
    }
    val permission = rememberLauncherForActivityResult(StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) enable()
    }
    return SiteBlockingControl(
        wanted = wanted,
        stopped = wanted && state == SiteBlockingState.OFF,
        problem = when {
            !wanted -> null
            state == SiteBlockingState.OFF -> R.string.sites_stopped
            SiteBlocking.isBypassedByPrivateDns(context) -> R.string.sites_private_dns
            state == SiteBlockingState.UNREACHABLE -> R.string.sites_unreachable
            else -> null
        },
        turnOn = {
            val intent = SiteBlocking.permissionIntent(context)
            if (intent == null) enable() else permission.launch(intent)
        },
        turnOff = {
            if (askToTurnOff()) {
                SiteBlocking.disable(context)
                wanted = false
            }
        },
    )
}
