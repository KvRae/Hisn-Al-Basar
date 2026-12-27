package com.kvrae.faraj.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.faraj.R
import com.kvrae.faraj.blocking.PeopleBlur
import com.kvrae.faraj.domain.detection.Strictness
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
        } else Text(stringResource(R.string.blur_needs_android_14))
    }
}

@Composable
private fun StrictnessChoice(selected: Strictness, onSelect: (Strictness) -> Unit) {
    Column {
        Text(stringResource(R.string.strictness), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Strictness.entries.forEach { level ->
                FilterChip(
                    selected = selected == level,
                    onClick = { onSelect(level) },
                    label = { Text(stringResource(level.label)) }
                )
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
