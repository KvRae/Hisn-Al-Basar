package com.kvrae.hisn.ui.sites

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.sites.OwnSites
import com.kvrae.hisn.ui.common.MainButton

/** A field for one more site. [sites] are the ones that are there already. */
@Composable
fun AddSite(sites: Set<String>, onAdd: (String) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    var text by rememberSaveable { mutableStateOf("") }
    var problem by rememberSaveable { mutableStateOf<Int?>(null) }
    fun add() {
        val site = OwnSites.parse(text)
        problem = when {
            site == null -> R.string.own_sites_wrong
            sites.size >= OwnSites.MOST -> R.string.own_sites_full
            else -> null
        }
        if (site == null || problem != null) return
        onAdd(site)
        text = ""
    }
    OutlinedTextField(
        text, { text = it; problem = null }, Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.own_sites_field)) },
        // An address is written from left to right in Arabic too.
        textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
        supportingText = problem?.let { { Text(stringResource(it)) } }, isError = problem != null, singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions { add() },
    )
    MainButton(stringResource(R.string.own_sites_add), enabled = text.isNotBlank(), onClick = ::add)
}
