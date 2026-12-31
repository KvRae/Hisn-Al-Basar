package com.kvrae.hisn.ui.common

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** A card that opens something, and [sinks] under the finger. */
@Composable
fun TapCard(
    onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurface, content: @Composable () -> Unit,
) {
    val touches = remember { MutableInteractionSource() }
    Surface(
        onClick, modifier.sinks(touches), shape = MaterialTheme.shapes.large, color = color, contentColor = contentColor,
        interactionSource = touches, content = content
    )
}
