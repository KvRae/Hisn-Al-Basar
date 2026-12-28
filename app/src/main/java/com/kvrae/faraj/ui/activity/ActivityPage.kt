package com.kvrae.faraj.ui.activity

import android.content.Context
import android.content.pm.PackageManager
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.faraj.R
import com.kvrae.faraj.domain.detection.Outcome
import com.kvrae.faraj.domain.detection.ScanEntry
import com.kvrae.faraj.domain.detection.inShort
import com.kvrae.faraj.ui.common.Note
import com.kvrae.faraj.ui.common.Page
import java.util.Date

private const val SHOWN = 12

/** What Faraj did lately, in words, and a way to check it on a photo. */
@Composable
fun ActivityPage(scans: List<ScanEntry>, photo: @Composable () -> Unit) = Page(
    stringResource(R.string.activity_title), stringResource(R.string.activity_explanation)
) {
    photo()
    val entries = scans.inShort().take(SHOWN)
    if (entries.isEmpty()) Note(stringResource(R.string.activity_empty))
    Column {
        entries.forEach { entry ->
            Entry(entry)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun Entry(entry: ScanEntry) {
    val context = LocalContext.current
    val name = remember(entry.app) { context.nameOf(entry.app) }
    val closed = entry.outcome == Outcome.CLOSED
    val color = MaterialTheme.colorScheme.run { if (closed) error else primary }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(if (closed) R.drawable.ic_permissions else R.drawable.ic_check), null,
            tint = color
        )
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            Text(
                DateFormat.getTimeFormat(context).format(Date(entry.at)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            stringResource(if (closed) R.string.outcome_closed else R.string.outcome_clear),
            style = MaterialTheme.typography.labelMedium, color = color
        )
    }
}

private fun Context.nameOf(app: String) = try {
    packageManager.getApplicationInfo(app, 0).loadLabel(packageManager).toString()
} catch (_: PackageManager.NameNotFoundException) {
    app
}
