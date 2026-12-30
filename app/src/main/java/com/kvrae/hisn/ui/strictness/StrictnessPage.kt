package com.kvrae.hisn.ui.strictness

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.ui.common.LockNote
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.ToggleRow
import com.kvrae.hisn.ui.common.TwoWays

/** How sure Hisn must be before it closes an app. The setup shows it too, and goes on with [onNext]. */
@Composable
fun StrictnessPage(
    settings: Settings, update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit, onNext: (() -> Unit)? = null,
) = Page(
    stringResource(R.string.strictness), stringResource(R.string.strictness_explanation), onBack = onBack,
    footer = onNext?.let { { MainButton(stringResource(R.string.next), onClick = it) } }
) {
    // The only setting that can be changed while protection is on.
    StrictnessChoice(settings.strictness) { level -> update { it.copy(strictness = level) } }
    val locked = WaitingTime.isLocked(settings)
    LockNote(locked)
    ToggleRow(
        stringResource(R.string.thorough), settings.thorough, stringResource(R.string.thorough_text), !locked
    ) { on -> update { it.copy(thorough = on) } }
    // In the setup, the user has just agreed to it. Null brings the disclosure back, because only that may
    // switch reading on.
    if (onNext == null) ToggleRow(
        stringResource(R.string.read_text), settings.readText == true, stringResource(R.string.read_text_text), !locked
    ) { on -> update { it.copy(readText = if (on) null else false) } }
    TwoWays(blocking = true)
}
