package com.kvrae.hisn.ui.strictness

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.detection.Strictness
import com.kvrae.hisn.ui.common.Option
import com.kvrae.hisn.ui.theme.HisnTheme

/** Explains what each level blocks and what it costs, the most protective one first. */
@Composable
fun StrictnessChoice(selected: Strictness, enabled: Boolean = true, onSelect: (Strictness) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Strictness.entries.reversed().forEach { level ->
            Option(
                stringResource(level.label), stringResource(level.blocks), level == selected, enabled,
                stringResource(level.cost)
            ) { onSelect(level) }
        }
    }
}

val Strictness.label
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
private fun StrictnessChoicePreview() = HisnTheme { StrictnessChoice(Strictness.STRICT) {} }
