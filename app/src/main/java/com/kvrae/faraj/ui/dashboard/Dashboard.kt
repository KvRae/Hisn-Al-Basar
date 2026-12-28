package com.kvrae.faraj.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.faraj.R
import com.kvrae.faraj.capture.ScreenCaptureService
import com.kvrae.faraj.domain.detection.EngineState
import com.kvrae.faraj.domain.setup.stepsFor
import com.kvrae.faraj.guard.ProtectionAlerts
import com.kvrae.faraj.setup.SetupScreens
import com.kvrae.faraj.setup.isXiaomi
import com.kvrae.faraj.ui.banking.BankingSection
import com.kvrae.faraj.ui.common.LanguageChoice
import com.kvrae.faraj.ui.common.ToggleRow
import com.kvrae.faraj.ui.setup.SetupFlow
import com.kvrae.faraj.ui.setup.SetupReminder
import com.kvrae.faraj.ui.sites.SiteBlockingToggle

@Composable
fun Dashboard(state: DashboardState, viewModel: DashboardViewModel, modifier: Modifier) {
    val context = LocalContext.current
    val settings = state.settings
    val scans by viewModel.scans.collectAsStateWithLifecycle()
    val photo by viewModel.photo.collectAsStateWithLifecycle()

    var canNotify by remember { mutableStateOf(ProtectionAlerts.canNotify(context)) }
    LifecycleResumeEffect(Unit) {
        canNotify = ProtectionAlerts.canNotify(context)
        onPauseOrDispose {}
    }
    val steps = remember { stepsFor(ScreenCaptureService.isNeeded, isXiaomi) }
    val next = state.nextStep(steps, canNotify)
    // Opens by itself right after consent and whenever protection can't work.
    var showSetup by rememberSaveable { mutableStateOf(settings.enabled && next != null) }
    if (showSetup && next != null) {
        SetupFlow(
            step = next,
            steps = steps,
            onConfirm = {
                viewModel.update { it.copy(confirmedSteps = it.confirmedSteps + next.name) }
            },
            onNotificationsChanged = { canNotify = ProtectionAlerts.canNotify(context) },
            onClose = { showSetup = false },
        )
    }

    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.app_name),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineLarge
                )
                LanguageChoice(settings.language, viewModel::setLanguage)
            }
        }
        item {
            ToggleRow(stringResource(R.string.protection), settings.enabled) { on ->
                viewModel.setProtection(on)
                showSetup = on
            }
        }
        item { EngineStatus(state.engine) { SetupScreens.openPlayServices(context) } }
        if (next != null) item { SetupReminder(next) { showSetup = true } }
        item { DetectionSettings(settings, viewModel::update) }
        item { SiteBlockingToggle() }
        item { BankingSection(state, viewModel::startBreak, viewModel::update) }
        item { PhotoTest(photo, state.engine is EngineState.Ready, viewModel::testPhoto) }
        recentScans(scans)
    }
}
