package com.kvrae.hisn.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R

/** What blocking and blurring each do, side by side: people took one for the other. This page is about one of them. */
@Composable
fun TwoWays(blocking: Boolean) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(stringResource(R.string.ways_title), style = MaterialTheme.typography.titleSmall)
    Way(R.drawable.ic_strictness, R.string.way_block, R.string.way_block_text, here = blocking)
    Way(R.drawable.ic_people, R.string.way_blur, R.string.way_blur_text, here = !blocking)
}

@Composable
private fun Way(icon: Int, title: Int, text: Int, here: Boolean) = Surface(
    Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.run { if (here) secondaryContainer else surface },
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.run { if (here) primary else outlineVariant })
) {
    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ArchIcon(icon)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                if (here) stringResource(R.string.way_here, stringResource(title)) else stringResource(title),
                style = MaterialTheme.typography.titleSmall
            )
            Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
