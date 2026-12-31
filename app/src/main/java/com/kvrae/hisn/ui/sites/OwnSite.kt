package com.kvrae.hisn.ui.sites

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import java.net.IDN

/** One of the user's own sites, with a button to remove it. */
@Composable
fun OwnSite(site: String, removable: Boolean, onRemove: () -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically
) {
    val name = IDN.toUnicode(site)
    Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    if (removable) IconButton(onRemove) {
        Icon(
            painterResource(R.drawable.ic_cross), stringResource(R.string.own_sites_remove, name),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
