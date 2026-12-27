package com.kvrae.faraj.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.faraj.R
import com.kvrae.faraj.capture.ProtectionService
import com.kvrae.faraj.capture.ScreenCaptureService
import com.kvrae.faraj.data.detection.EngineState
import com.kvrae.faraj.data.detection.ScanEngine
import com.kvrae.faraj.data.detection.ScanLog
import com.kvrae.faraj.domain.protection.BreakPolicy
import com.kvrae.faraj.domain.settings.Settings
import com.kvrae.faraj.domain.setup.SetupStep
import com.kvrae.faraj.domain.setup.stepsFor
import com.kvrae.faraj.guard.ProtectionAlerts
import com.kvrae.faraj.setup.isXiaomi
import com.kvrae.faraj.ui.banking.BankingSection
import com.kvrae.faraj.ui.common.ToggleRow
import com.kvrae.faraj.ui.setup.SetupFlow
import com.kvrae.faraj.ui.setup.SetupReminder
import com.kvrae.faraj.ui.sites.SiteBlockingToggle
import kotlinx.coroutines.delay

@Composable
fun Dashboard(
    settings: Settings,
    update: ((Settings) -> Settings) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val connected by ProtectionService.connected.collectAsStateWithLifecycle()
    val capture by ScreenCaptureService.running.collectAsStateWithLifecycle()
    val engine by ScanEngine.state.collectAsStateWithLifecycle()
    val log by ScanLog.entries.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { ScanEngine.load(context) }

    var canNotify by remember { mutableStateOf(ProtectionAlerts.canNotify(context)) }
    LifecycleResumeEffect(Unit) {
        canNotify = ProtectionAlerts.canNotify(context)
        onPauseOrDispose {}
    }
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(5_000)
            value = System.currentTimeMillis()
        }
    }
    val onBreak = !connected && BreakPolicy.isOnBreak(settings.breakUntil, now)

    val steps = remember { stepsFor(ScreenCaptureService.isNeeded, isXiaomi) }
    val next = steps.firstOrNull { step ->
        when (step) {
            SetupStep.ACCESSIBILITY -> !connected
            SetupStep.SCREEN_CAPTURE -> capture == null
            SetupStep.NOTIFICATIONS -> !canNotify
            else -> step.name !in settings.confirmedSteps
        }
    }.takeUnless { onBreak }
    // Opens by itself right after consent and whenever protection can't work.
    var showSetup by rememberSaveable { mutableStateOf(settings.enabled && next != null) }
    if (showSetup && next != null) {
        SetupFlow(
            step = next,
            steps = steps,
            onConfirm = { update { it.copy(confirmedSteps = it.confirmedSteps + next.name) } },
            onNotificationsChanged = { canNotify = ProtectionAlerts.canNotify(context) },
            onClose = { showSetup = false },
        )
    }

    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                stringResource(R.string.app_name),
                Modifier.padding(top = 24.dp),
                style = MaterialTheme.typography.headlineLarge
            )
        }
        item {
            ToggleRow(stringResource(R.string.protection), settings.enabled) { on ->
                update { it.copy(enabled = on) }
                showSetup = on
                if (!on) ScreenCaptureService.stop(context)
            }
        }
        item { EngineStatus(engine) }
        if (next != null) item { SetupReminder(next) { showSetup = true } }
        item { DetectionSettings(settings, update) }
        item { SiteBlockingToggle() }
        item { BankingSection(settings, now, connected, update) }
        item { PhotoTest(settings, engine is EngineState.Ready) }
        recentScans(log)
    }
}

@Composable
private fun EngineStatus(engine: EngineState) = Text(
    when (engine) {
        EngineState.Idle, EngineState.Loading -> stringResource(R.string.model_loading)
        is EngineState.Ready -> stringResource(R.string.model_ready, engine.accelerator)
        is EngineState.Failed -> stringResource(R.string.model_failed, engine.message)
    }
)
