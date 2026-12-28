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
import com.kvrae.faraj.domain.detection.BlurTarget

/** Whose pictures to blur. */
@Composable
fun BlurTargetChoice(selected: BlurTarget, onSelect: (BlurTarget) -> Unit) {
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BlurTarget.entries.forEach { target ->
                FilterChip(
                    selected = selected == target,
                    onClick = { onSelect(target) },
                    label = { Text(stringResource(target.label)) }
                )
            }
        }
        if (selected != BlurTarget.EVERYONE) {
            Text(
                stringResource(R.string.blur_unsure),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val BlurTarget.label
    get() = when (this) {
        BlurTarget.WOMEN -> R.string.blur_women
        BlurTarget.MEN -> R.string.blur_men
        BlurTarget.EVERYONE -> R.string.blur_everyone
    }
