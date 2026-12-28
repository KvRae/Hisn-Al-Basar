package com.kvrae.faraj.ui.common

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.kvrae.faraj.domain.settings.Language

/** Offers the other language in its own words, so that it can be found without knowing this one. */
@Composable
fun LanguageChoice(
    current: Language, onChoose: (Language) -> Unit,
    modifier: Modifier = Modifier, color: Color = Color.Unspecified,
) {
    val other = Language.entries.first { it != current }
    TextButton({ onChoose(other) }, modifier) { Text(other.ownName, color = color) }
}
