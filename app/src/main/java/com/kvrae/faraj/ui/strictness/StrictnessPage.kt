package com.kvrae.faraj.ui.strictness

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kvrae.faraj.R
import com.kvrae.faraj.domain.settings.Settings
import com.kvrae.faraj.ui.common.Page
import com.kvrae.faraj.ui.common.ToggleRow

/** How sure Faraj must be before it closes an app. */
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
    }
