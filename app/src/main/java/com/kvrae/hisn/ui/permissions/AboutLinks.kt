package com.kvrae.hisn.ui.permissions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R

/** Small, at the end of the page: for whoever wants to know more. */
@Composable
fun AboutLinks(onLicences: () -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Link(R.string.licences, onLicences)
    }
}

@Composable
private fun Link(label: Int, onClick: () -> Unit) = TextButton(onClick) {
    Text(
        stringResource(label), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
