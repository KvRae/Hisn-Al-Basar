package com.kvrae.faraj.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kvrae.faraj.R
import com.kvrae.faraj.domain.detection.Strictness
import com.kvrae.faraj.ui.theme.FarajTheme

/** Explains what each level blocks and what it costs, the most protective one first. */
@Composable
fun StrictnessChoice(selected: Strictness, onSelect: (Strictness) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.strictness), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.strictness_explanation),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Strictness.entries.reversed().forEach { level ->
            StrictnessOption(level, level == selected) { onSelect(level) }
        }
    }
}

@Composable
private fun StrictnessOption(level: Strictness, selected: Boolean, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) colors.secondaryContainer else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .selectable(selected, role = Role.RadioButton, onClick = onSelect)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected, onClick = null) // the whole row can be tapped
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(level.label), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(level.blocks), style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(level.cost),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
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

private val Strictness.blocks
    get() = when (this) {
        Strictness.RELAXED -> R.string.relaxed_blocks
        Strictness.BALANCED -> R.string.balanced_blocks
        Strictness.STRICT -> R.string.strict_blocks
    }

private val Strictness.cost
    get() = when (this) {
        Strictness.RELAXED -> R.string.relaxed_cost
        Strictness.BALANCED -> R.string.balanced_cost
        Strictness.STRICT -> R.string.strict_cost
    }

@Preview(showBackground = true)
@Composable
private fun StrictnessChoicePreview() = FarajTheme { StrictnessChoice(Strictness.STRICT) {} }
