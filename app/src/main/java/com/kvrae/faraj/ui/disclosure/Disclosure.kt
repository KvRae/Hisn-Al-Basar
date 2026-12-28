package com.kvrae.faraj.ui.disclosure

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.faraj.R
import com.kvrae.faraj.ui.common.MainButton
import com.kvrae.faraj.ui.common.Page
import com.kvrae.faraj.ui.common.Point

/** What Faraj sees, does and keeps. Google Play requires this before the accessibility service. */
@Composable
fun Disclosure(onAccept: () -> Unit, onDecline: () -> Unit, onBack: () -> Unit) = Column {
    Page(
        stringResource(R.string.disclosure_title), stringResource(R.string.disclosure_service),
        Modifier.weight(1f), onBack
    ) {
        Point(stringResource(R.string.disclosure_app))
        Point(stringResource(R.string.disclosure_pictures))
        Point(stringResource(R.string.disclosure_cover))
        Point(stringResource(R.string.disclosure_blur))
        Surface(
            shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.disclosure_kept),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    stringResource(R.string.disclosure_private),
                    style = MaterialTheme.typography.bodyMedium
                )
                Point(stringResource(R.string.disclosure_never_saved))
                Point(stringResource(R.string.disclosure_never_sent))
            }
        }
        Text(
            stringResource(R.string.disclosure_off),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Surface(shadowElevation = 8.dp) {
        Column(
            Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                stringResource(R.string.disclosure_question),
                style = MaterialTheme.typography.titleSmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onDecline, Modifier.weight(1f).heightIn(min = 54.dp),
                    shape = MaterialTheme.shapes.medium
                ) { Text(stringResource(R.string.decline)) }
                MainButton(stringResource(R.string.accept), Modifier.weight(1.3f), onClick = onAccept)
            }
        }
    }
}
