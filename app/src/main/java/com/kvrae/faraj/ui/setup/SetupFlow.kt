package com.kvrae.faraj.ui.setup

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Activity
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kvrae.faraj.R
import com.kvrae.faraj.capture.ScreenCaptureService
import com.kvrae.faraj.domain.setup.SetupStep
import com.kvrae.faraj.guard.ProtectionAlerts
import com.kvrae.faraj.setup.SetupScreens
import kotlinx.coroutines.launch

/** Leads through the [steps] one by one, opening the right settings screen for each. */
@Composable
fun SetupFlow(
    step: SetupStep,
    steps: List<SetupStep>,
    onConfirm: () -> Unit,
    onNotificationsChanged: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val askForCapture = rememberLauncherForActivityResult(StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            ScreenCaptureService.start(context, data)
        }
    }
    val askToNotify = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        onNotificationsChanged()
        // After two refusals Android no longer asks, so show the switch itself.
        val canAskAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            (context as? Activity)?.shouldShowRequestPermissionRationale(POST_NOTIFICATIONS) == true
        if (!granted && !canAskAgain) SetupScreens.openNotifications(context)
        if (granted) ProtectionAlerts.refresh(context)
    }
    SetupDialog(
        step = step,
        number = steps.indexOf(step) + 1,
        total = steps.size,
        onOpen = {
            when (step) {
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
        onConfirm = onConfirm,
        onClose = onClose,
    )
}

/** Shown on the dashboard while a step is still open. */
@Composable
fun SetupReminder(step: SetupStep, onContinue: () -> Unit) {
    Column {
        Text(
            stringResource(
                if (step.required) R.string.setup_missing_required
                else R.string.setup_missing_optional
            ),
            color = if (step.required) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(onContinue) { Text(stringResource(R.string.setup_finish)) }
    }
}
