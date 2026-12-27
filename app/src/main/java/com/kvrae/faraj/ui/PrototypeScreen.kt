package com.kvrae.faraj.ui

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.kvrae.faraj.blocking.PeopleBlur
import com.kvrae.faraj.capture.ProtectionService
import com.kvrae.faraj.capture.ScreenCaptureService
import com.kvrae.faraj.data.detection.EngineState
import com.kvrae.faraj.data.detection.ScanEngine
import com.kvrae.faraj.data.detection.ScanLog
import com.kvrae.faraj.data.settings.SettingsStore
import com.kvrae.faraj.domain.detection.ScanResult
import com.kvrae.faraj.domain.detection.Strictness
import com.kvrae.faraj.domain.protection.BreakPolicy
import com.kvrae.faraj.domain.settings.Settings
import com.kvrae.faraj.domain.setup.SetupStep
import com.kvrae.faraj.domain.setup.stepsFor
import com.kvrae.faraj.guard.ProtectionAlerts
import com.kvrae.faraj.setup.SetupScreens
import com.kvrae.faraj.setup.isXiaomi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PrototypeScreen() {
    val context = LocalContext.current
    val store = remember { SettingsStore.get(context) }
    val settings by store.settings.collectAsStateWithLifecycle()
    Scaffold(Modifier.fillMaxSize()) { padding ->
        val modifier = Modifier.padding(padding).padding(horizontal = 20.dp)
        if (settings.consented) {
            Dashboard(settings, store::update, modifier)
        } else {
            Disclosure(
                onAccept = { store.update { it.copy(consented = true, enabled = true) } },
                onDecline = { (context as? Activity)?.finish() },
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun Disclosure(onAccept: () -> Unit, onDecline: () -> Unit, modifier: Modifier) {
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text(
                stringResource(R.string.disclosure_title),
                Modifier.padding(top = 24.dp),
                style = MaterialTheme.typography.headlineMedium
            )
        }
        item { Text(stringResource(R.string.disclosure_body)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onAccept) { Text(stringResource(R.string.accept)) }
                OutlinedButton(onDecline) { Text(stringResource(R.string.decline)) }
            }
        }
    }
}

@Composable
private fun Dashboard(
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

    val askForCapture = rememberLauncherForActivityResult(StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            ScreenCaptureService.start(context, data)
        }
    }

    var canNotify by remember { mutableStateOf(ProtectionAlerts.canNotify(context)) }
    LifecycleResumeEffect(Unit) {
        canNotify = ProtectionAlerts.canNotify(context)
        onPauseOrDispose {}
    }
    val askToNotify = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        canNotify = ProtectionAlerts.canNotify(context)
        // After two refusals Android no longer asks, so show the switch itself.
        val canAskAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            (context as? Activity)?.shouldShowRequestPermissionRationale(POST_NOTIFICATIONS) == true
        if (!granted && !canAskAgain) SetupScreens.openNotifications(context)
        if (granted) ProtectionAlerts.refresh(context)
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
    }
    // Opens by itself right after consent and whenever protection can't work.
    var showSetup by rememberSaveable { mutableStateOf(settings.enabled && next != null && !onBreak) }
    if (showSetup && next != null && !onBreak) {
        SetupDialog(
            step = next,
            number = steps.indexOf(next) + 1,
            total = steps.size,
            onOpen = {
                when (next) {
                    SetupStep.ACCESSIBILITY -> SetupScreens.openAccessibility(context)
                    SetupStep.SCREEN_CAPTURE -> askForCapture.launch(
                        context.getSystemService(MediaProjectionManager::class.java)
                            .createScreenCaptureIntent()
                    )
                    SetupStep.NOTIFICATIONS ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            askToNotify.launch(POST_NOTIFICATIONS)
                        } else SetupScreens.openNotifications(context)
                    SetupStep.AUTOSTART -> SetupScreens.openAutostart(context)
                    SetupStep.BATTERY -> SetupScreens.openBattery(context)
                }
            },
            onConfirm = { update { it.copy(confirmedSteps = it.confirmedSteps + next.name) } },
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
        item {
            Text(
                when (val state = engine) {
                    EngineState.Idle, EngineState.Loading -> stringResource(R.string.model_loading)
                    is EngineState.Ready -> stringResource(R.string.model_ready, state.accelerator)
                    is EngineState.Failed -> stringResource(R.string.model_failed, state.message)
                }
            )
        }
        if (next != null && !onBreak) item {
            Column {
                Text(
                    stringResource(
                        if (next.required) R.string.setup_missing_required
                        else R.string.setup_missing_optional
                    ),
                    color = if (next.required) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button({ showSetup = true }) { Text(stringResource(R.string.setup_finish)) }
            }
        }
        item {
            Text(stringResource(R.string.strictness), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Strictness.entries.forEach { level ->
                    FilterChip(
                        selected = settings.strictness == level,
                        onClick = { update { it.copy(strictness = level) } },
                        label = { Text(stringResource(level.label)) }
                    )
                }
            }
        }
        item {
            ToggleRow(stringResource(R.string.thorough), settings.thorough) { on ->
                update { it.copy(thorough = on) }
            }
        }
        item {
            if (PeopleBlur.isSupported) {
                ToggleRow(stringResource(R.string.blur_people), settings.blurPeople) { on ->
                    update { it.copy(blurPeople = on) }
                }
            } else Text(stringResource(R.string.blur_needs_android_14))
        }
        item { SiteBlockingToggle() }
        item { BankingSection(settings, now, connected, update) }
        item { PhotoTest(settings, engine is EngineState.Ready) }
        item {
            HorizontalDivider()
            Text(
                stringResource(R.string.recent_scans),
                Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.titleMedium
            )
        }
        items(log, key = { it.id }) { entry ->
            Column {
                Text(entry.app, style = MaterialTheme.typography.labelLarge)
                Text(stringResource(R.string.capture_time, entry.captureMs))
                ResultText(entry.result)
            }
        }
    }
}

private val Strictness.label
    get() = when (this) {
        Strictness.RELAXED -> R.string.relaxed
        Strictness.BALANCED -> R.string.balanced
        Strictness.STRICT -> R.string.strict
    }

@Composable
internal fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

/** Checks one photo through the same pipeline, without needing any permission. */
@Composable
private fun PhotoTest(settings: Settings, ready: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<ScanResult?>(null) }
    var failed by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            result = null
            val bitmap = withContext(Dispatchers.IO) { decode(context, uri) }
            failed = bitmap == null
            if (bitmap != null) {
                result = ScanEngine.scan(bitmap, settings.strictness, settings.thorough)
            }
        }
    }
    Column {
        OutlinedButton(
            onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            enabled = ready
        ) { Text(stringResource(R.string.test_photo)) }
        result?.let { ResultText(it) }
        if (failed) Text(stringResource(R.string.photo_failed))
    }
}

@Composable
private fun ResultText(result: ScanResult) {
    val scores = result.worst
    Text(
        stringResource(
            R.string.scan_result,
            stringResource(if (result.blocked) R.string.blocked else R.string.allowed),
            (scores.explicit * 100).toInt(), (scores.sexy * 100).toInt(),
            result.regionsScanned, result.inferenceMs
        ),
        color = if (result.blocked) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurface
    )
}

private fun decode(context: Context, uri: Uri): Bitmap? = try {
    val resolver = context.contentResolver
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    options.inSampleSize = 1
    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 2400) {
        options.inSampleSize *= 2
    }
    options.inJustDecodeBounds = false
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
} catch (_: java.io.IOException) {
    null
}
