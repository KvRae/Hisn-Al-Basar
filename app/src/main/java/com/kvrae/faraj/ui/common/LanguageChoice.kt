package com.kvrae.faraj.ui.common

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.kvrae.faraj.domain.settings.Language

/** Offers the other language in its own words, so that it can be found without knowing this one. */
@Composable
fun LanguageChoice(current: Language, onChoose: (Language) -> Unit) {
    val other = Language.entries.first { it != current }
    TextButton({ onChoose(other) }) { Text(other.ownName) }
}
