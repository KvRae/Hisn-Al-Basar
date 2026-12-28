package com.kvrae.faraj.ui.disclosure

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.faraj.R
import com.kvrae.faraj.domain.settings.Language
import com.kvrae.faraj.ui.common.LanguageChoice

@Composable
fun Disclosure(
    language: Language,
    onLanguage: (Language) -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier,
) {
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { LanguageChoice(language, onLanguage) }
        item {
            Text(
                stringResource(R.string.disclosure_title),
                Modifier.padding(top = 24.dp),
                style = MaterialTheme.typography.headlineMedium
            )
        }
        item { Text(stringResource(R.string.disclosure_body)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onAccept) { Text(stringResource(R.string.accept)) }
                OutlinedButton(onDecline) { Text(stringResource(R.string.decline)) }
            }
        }
    }
}
