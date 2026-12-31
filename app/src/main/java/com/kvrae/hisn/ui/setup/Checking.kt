package com.kvrae.hisn.ui.setup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.kvrae.hisn.domain.setup.SetupStep
import kotlinx.coroutines.delay

private const val LOOK_EVERY_MS = 250L
private const val LOOKS = 16

/** Changed on a page of Android's settings, and not always there yet when the user comes back. */
private val SetupStep.isAppliedLate
    get() = this == SetupStep.ACCESSIBILITY || this == SetupStep.AUTOSTART || this == SetupStep.BATTERY

/**
 * Whether the app is looking right now. It starts with each of the [returns] from the settings, unless [byWord] only the
 * user knows, and gives up after four seconds. Once the switch is on, the [step] is over before that.
 */
@Composable
internal fun isChecking(step: SetupStep, byWord: Boolean, returns: Int, onCheck: () -> Unit): Boolean {
    val needed = step.isAppliedLate && !byWord
    var checked by remember(step) { mutableIntStateOf(0) }
    val check by rememberUpdatedState(onCheck)
    LaunchedEffect(step, needed, returns) {
        if (needed && checked < returns) repeat(LOOKS) {
            check()
            delay(LOOK_EVERY_MS)
        }
        checked = returns
    }
    return needed && checked < returns
}
