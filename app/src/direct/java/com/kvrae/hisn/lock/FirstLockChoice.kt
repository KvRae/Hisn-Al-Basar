package com.kvrae.hisn.lock

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * The lock in the first start. It goes on together with protection, right after Android's question: whoever leaves
 * the setup before has agreed to nothing and isn't locked in. If Android's question is declined, the page stays.
 */
@Composable
fun FirstLockChoice(onBack: () -> Unit, onNext: () -> Unit) {
    val context = LocalContext.current
    var failed by remember { mutableStateOf(false) }
    // Android's page doesn't always say what was answered, so look at what is the case.
    val question = rememberLauncherForActivityResult(StartActivityForResult()) {
        if (DeviceAdminLock.choose(context, on = true)) onNext()
    }
    FirstLockPage(
        failed,
        onTurnOn = {
            try {
                question.launch(DeviceAdminLock.question(context))
            } catch (_: ActivityNotFoundException) {
                failed = true
            }
        },
        onSkip = onNext, onBack = onBack,
    )
}
