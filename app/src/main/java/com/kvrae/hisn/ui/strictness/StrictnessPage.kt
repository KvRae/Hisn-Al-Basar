package com.kvrae.hisn.ui.strictness

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.ToggleRow

/** How sure Hisn must be before it closes an app. */
@Composable
fun StrictnessPage(settings: Settings, update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit) =
    Page(
        stringResource(R.string.strictness), stringResource(R.string.strictness_explanation),
        onBack = onBack
    ) {
        StrictnessChoice(settings.strictness) { level -> update { it.copy(strictness = level) } }
        ToggleRow(
            stringResource(R.string.thorough), settings.thorough, stringResource(R.string.thorough_text)
        ) { on -> update { it.copy(thorough = on) } }
        // Null brings the disclosure back, because only that may switch reading on.
        ToggleRow(
            stringResource(R.string.read_text), settings.readText == true, stringResource(R.string.read_text_text)
        ) { on -> update { it.copy(readText = if (on) null else false) } }
    }
