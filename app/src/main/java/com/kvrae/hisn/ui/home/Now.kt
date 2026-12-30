package com.kvrae.hisn.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight

/** What is the case now. It stands out if it is [active], so what is off can be told from what is on. */
@Composable
fun Now(text: String, active: Boolean) = Text(
    text, style = MaterialTheme.typography.bodySmall, fontWeight = if (active) FontWeight.SemiBold else null,
    color = MaterialTheme.colorScheme.run { if (active) primary else onSurfaceVariant }
)
