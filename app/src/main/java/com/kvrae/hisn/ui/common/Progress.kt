package com.kvrae.hisn.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R

/** Page [number] of [total] that follow each other. */
data class Progress(val number: Int, val total: Int)

/** Set where pages follow each other, so that every [Page] shows how far the user has come. */
val LocalProgress = staticCompositionLocalOf<Progress?> { null }

@Composable
fun ProgressBar(progress: Progress) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
        stringResource(R.string.setup_progress, progress.number, progress.total),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    LinearProgressIndicator({ progress.number.toFloat() / progress.total }, Modifier.fillMaxWidth())
}
