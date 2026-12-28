package com.kvrae.faraj.ui.banking

import android.text.format.DateFormat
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
import com.kvrae.faraj.R
import com.kvrae.faraj.data.apps.TrustedApps
import com.kvrae.faraj.domain.protection.BreakPolicy
import com.kvrae.faraj.domain.settings.Settings
import com.kvrae.faraj.setup.SetupScreens
import com.kvrae.faraj.ui.common.MainButton
import com.kvrae.faraj.ui.common.Page
import com.kvrae.faraj.ui.common.Point
import com.kvrae.faraj.ui.dashboard.DashboardState
import com.kvrae.faraj.ui.theme.Deep
import com.kvrae.faraj.ui.theme.OnDeep
import java.util.Date

/** Two ways to use a bank app: a short break, or never scanning that app. */
@Composable
fun BankingPage(
    state: DashboardState, onStartBreak: () -> Unit,
    update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit,
) = Page(
    stringResource(R.string.banking_title), stringResource(R.string.banking_explanation), onBack = onBack
) {
    val chosen = state.settings.trustedApps.size
    var choosing by rememberSaveable { mutableStateOf(false) }
    BreakCard(state, onStartBreak)
    Point(stringResource(R.string.break_sites))
    Point(stringResource(R.string.break_reminder))
    Point(stringResource(R.string.break_manual), good = false)

    HorizontalDivider()
    Text(stringResource(R.string.trusted_title), style = MaterialTheme.typography.titleMedium)
    Text(
        stringResource(R.string.trusted_explanation, TrustedApps.MAX),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    OutlinedButton({ choosing = true }, Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.trusted_apps, chosen, TrustedApps.MAX))
    }
    if (choosing) TrustedAppsDialog(state.settings, update) { choosing = false }
}

@Composable
private fun BreakCard(state: DashboardState, onStartBreak: () -> Unit) = Surface(
    shape = MaterialTheme.shapes.large, color = Deep, contentColor = Color.White
) {
    val context = LocalContext.current
    val left = BreakPolicy.left(state.settings.breakStarts, state.now)
    Column(
        Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (state.onBreak) {
            val end = DateFormat.getTimeFormat(context).format(Date(state.settings.breakUntil))
            Text(stringResource(R.string.break_notification, end))
            MainButton(stringResource(R.string.turn_back_on), bright = true) {
                SetupScreens.openAccessibility(context)
            }
        } else {
            Text(stringResource(R.string.break_length), style = MaterialTheme.typography.titleLarge)
            Text(pluralStringResource(R.plurals.breaks_left, left, left), color = OnDeep)
            if (state.serviceOn && left > 0) {
                MainButton(stringResource(R.string.break_confirm), bright = true, onClick = onStartBreak)
            } else if (!state.serviceOn) {
                Text(stringResource(R.string.break_not_needed), color = OnDeep)
            }
        }
    }
}
