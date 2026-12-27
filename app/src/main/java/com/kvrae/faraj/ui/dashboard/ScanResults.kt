package com.kvrae.faraj.ui.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.faraj.R
import com.kvrae.faraj.domain.detection.ScanEntry
import com.kvrae.faraj.domain.detection.ScanResult

/** Scores and timings of recent scans, for tuning. */
fun LazyListScope.recentScans(log: List<ScanEntry>) {
    item {
        HorizontalDivider()
        Text(
            stringResource(R.string.recent_scans),
            Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.titleMedium
        )
    }
    items(log, key = { it.id }) { entry ->
        Column {
            Text(entry.app, style = MaterialTheme.typography.labelLarge)
            Text(stringResource(R.string.capture_time, entry.captureMs))
            ResultText(entry.result)
        }
    }
}

@Composable
fun ResultText(result: ScanResult) {
    val scores = result.worst
    Text(
        stringResource(
            R.string.scan_result,
            stringResource(if (result.blocked) R.string.blocked else R.string.allowed),
            (scores.explicit * 100).toInt(), (scores.sexy * 100).toInt(),
            result.regionsScanned, result.inferenceMs
        ),
        color = if (result.blocked) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurface
    )
}
