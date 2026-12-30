package com.kvrae.hisn.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private const val CHOOSE_MS = 220

/** One of several choices, of which one is [selected]: its colour then flows in, without composing the card again. [detail] is in smaller letters, such as what it costs. */
@Composable
fun Option(
    title: String, text: String, selected: Boolean, enabled: Boolean, detail: String? = null, onSelect: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val touches = remember { MutableInteractionSource() }
    val chosen = animateFloatAsState(if (selected) 1f else 0f, tween(CHOOSE_MS), label = "chosen")
    Surface(
        Modifier.sinks(touches).alpha(if (enabled || selected) 1f else 0.6f).clip(shape).drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            // Half of it is outside and clipped away.
            val line = Stroke(2.dp.toPx())
            onDrawWithContent {
                drawOutline(outline, lerp(colors.surface, colors.secondaryContainer, chosen.value))
                drawContent()
                drawOutline(outline, lerp(colors.outlineVariant, colors.primary, chosen.value), style = line)
            }
        },
        color = Color.Transparent, contentColor = colors.onSurface
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .selectable(selected, touches, LocalIndication.current, enabled, Role.RadioButton, onSelect)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected, onClick = null, enabled = enabled) // the whole row can be tapped
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(text, style = MaterialTheme.typography.bodyMedium)
                if (detail != null) Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
                )
            }
        }
    }
}
