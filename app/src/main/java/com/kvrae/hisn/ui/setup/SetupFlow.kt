package com.kvrae.hisn.ui.setup

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Activity
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.kvrae.hisn.capture.ScreenCaptureService
import com.kvrae.hisn.domain.setup.SetupStep
import com.kvrae.hisn.guard.ProtectionAlerts
import com.kvrae.hisn.setup.SetupScreens
import com.kvrae.hisn.ui.common.Progress
import kotlinx.coroutines.launch

/**
 * Leads through the [steps] that protection needs one by one, or through a single [step] that adds a layer, and opens the
 * right settings screen for each. [strength] is how strong protection is before it. [byWord]: only the user knows.
 * [onCheck] reads the phone's settings again.
 */
@Composable
fun SetupFlow(
    step: SetupStep,
    steps: List<SetupStep>,
    strength: Float,
    byWord: Boolean,
    onConfirm: () -> Unit,
    onCheck: () -> Unit,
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
        onCheck()
        // After two refusals Android no longer asks, and never about a single kind of notification.
        val canAskAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            (context as? Activity)?.shouldShowRequestPermissionRationale(POST_NOTIFICATIONS) == true
        if (!ProtectionAlerts.canNotify(context) && !canAskAgain) SetupScreens.openNotifications(context)
        if (granted) ProtectionAlerts.refresh(context)
    }
    SetupPage(
        step = step,
        progress = if (step.required && steps.size > 1) Progress(steps.indexOf(step) + 1, steps.size) else null,
        strength = strength,
        byWord = byWord,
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
        onCheck = onCheck,
        onConfirm = onConfirm,
        onClose = onClose,
    )
}
