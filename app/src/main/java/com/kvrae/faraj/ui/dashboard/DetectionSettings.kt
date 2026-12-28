package com.kvrae.faraj.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.faraj.R
import com.kvrae.faraj.blocking.PeopleBlur
import com.kvrae.faraj.domain.settings.Settings
import com.kvrae.faraj.ui.common.ToggleRow

/** How strictly to scan, and what to do with pictures of people. */
@Composable
fun DetectionSettings(settings: Settings, update: ((Settings) -> Settings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StrictnessChoice(settings.strictness) { level -> update { it.copy(strictness = level) } }
        ToggleRow(stringResource(R.string.thorough), settings.thorough) { on ->
            update { it.copy(thorough = on) }
        }
        if (PeopleBlur.isSupported) {
            ToggleRow(stringResource(R.string.blur_people), settings.blurPeople) { on ->
                update { it.copy(blurPeople = on) }
            }
            if (settings.blurPeople) {
                BlurTargetChoice(settings.blurTarget) { target -> update { it.copy(blurTarget = target) } }
            }
        } else Text(stringResource(R.string.blur_needs_android_14))
    }
}
