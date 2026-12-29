package com.kvrae.hisn.ui.licences

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.common.Page

/** Who made the parts of Hisn that aren't its own, and on which terms. Works without the internet. */
@Composable
fun LicencesPage(onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var file by rememberSaveable { mutableStateOf<String?>(null) }
    file?.let {
        BackHandler { file = null }
        return LicenceText(name, it) { file = null }
    }
    Page(stringResource(R.string.licences_title), stringResource(R.string.licences_explanation), onBack = onBack) {
        Kind.entries.forEach { kind ->
            Text(
                stringResource(kind.label), Modifier.padding(top = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium
            )
            Credit.entries.filter { it.kind == kind }.forEach { credit ->
                CreditCard(credit) { name = it.name; file = it.file }
            }
        }
    }
}

@Composable
private fun CreditCard(credit: Credit, onRead: (Licence) -> Unit) = Surface(
    Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(credit.title, style = MaterialTheme.typography.titleSmall)
        Text(stringResource(credit.about), style = MaterialTheme.typography.bodyMedium)
        for (line in listOf(credit.author, credit.source)) Text(
            line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        credit.licences.forEach { licence ->
            TextButton({ onRead(licence) }, Modifier.offset(x = (-12).dp)) {
                Text(stringResource(R.string.licence_read, licence.name))
            }
        }
    }
}
