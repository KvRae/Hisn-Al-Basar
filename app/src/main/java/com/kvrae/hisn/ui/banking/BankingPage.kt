package com.kvrae.hisn.ui.banking

import android.app.Activity
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.channel.selfRestart
import com.kvrae.hisn.data.apps.TrustedApps
import com.kvrae.hisn.domain.protection.BreakPolicy
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.guard.ComeBack
import com.kvrae.hisn.setup.SetupScreens
import com.kvrae.hisn.hold.Hold
import com.kvrae.hisn.ui.common.LockNote
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.Note
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Point
import com.kvrae.hisn.ui.dashboard.DashboardState
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep
import java.util.Date

/** Two ways to use a bank app: a short break, or never scanning that app. */
@Composable
fun BankingPage(
    state: DashboardState, breakFailed: Boolean, onStartBreak: (String) -> Unit,
    update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit,
) = Page(
    stringResource(R.string.banking_title), stringResource(R.string.banking_explanation), onBack = onBack
) {
    val chosen = state.settings.trustedApps.size
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (breakFailed) Note(stringResource(R.string.break_failed), problem = true)
    BreakCard(state, onStartBreak)
    Point(stringResource(R.string.break_offline))
    Point(stringResource(R.string.break_until))
    Point(stringResource(R.string.hold_vpn))
    Point(stringResource(R.string.banking_no_data))
    Point(stringResource(R.string.break_reminder))
    selfRestart.Explanation()

    HorizontalDivider()
    Text(stringResource(R.string.trusted_title), style = MaterialTheme.typography.titleMedium)
    Text(
        stringResource(R.string.trusted_explanation, TrustedApps.MAX),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val locked = WaitingTime.isLocked(state.settings)
    LockNote(locked)
    OutlinedButton({ choosing = true }, Modifier.fillMaxWidth(), enabled = !locked) {
        Text(stringResource(R.string.trusted_apps, chosen, TrustedApps.MAX))
    }
    if (choosing) TrustedAppsDialog(state.settings, update) { choosing = false }
}

@Composable
private fun BreakCard(state: DashboardState, onStartBreak: (String) -> Unit) = Surface(
    shape = MaterialTheme.shapes.large, color = Deep, contentColor = Color.White
) {
    val context = LocalContext.current
    var choosing by rememberSaveable { mutableStateOf(false) }
    var app by rememberSaveable { mutableStateOf("") }
    val permission = rememberLauncherForActivityResult(StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) onStartBreak(app)
    }
    if (choosing) BreakAppDialog(
        onChosen = {
            choosing = false
            app = it
            val question = Hold.permissionIntent(context)
            if (question == null) onStartBreak(it) else permission.launch(question)
        },
        onClose = { choosing = false },
    )
    val left = BreakPolicy.left(state.settings.breakStarts, state.now)
    Column(
        Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (state.onBreak) {
            val end = DateFormat.getTimeFormat(context).format(Date(state.settings.breakUntil))
            Text(stringResource(R.string.break_notification, end))
            MainButton(stringResource(R.string.turn_back_on), bright = true) {
                if (!ComeBack.start(context, again = true)) SetupScreens.openAccessibility(context)
            }
        } else {
            Text(stringResource(R.string.break_length), style = MaterialTheme.typography.titleLarge)
            Text(pluralStringResource(R.plurals.breaks_left, left, left), color = OnDeep)
            if (state.serviceOn && left > 0) {
                MainButton(stringResource(R.string.break_confirm), bright = true) { choosing = true }
            } else if (!state.serviceOn) {
                Text(stringResource(R.string.break_not_needed), color = OnDeep)
            }
        }
    }
}
