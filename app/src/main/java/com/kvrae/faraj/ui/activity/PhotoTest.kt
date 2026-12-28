package com.kvrae.faraj.ui.activity

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.faraj.R
import com.kvrae.faraj.ui.common.MainButton
import com.kvrae.faraj.ui.common.Point
import com.kvrae.faraj.ui.dashboard.PhotoTestResult

/** Shows what Faraj would do with one of the user's own photos. */
@Composable
fun PhotoTest(result: PhotoTestResult?, enabled: Boolean, onPicked: (Uri) -> Unit) = Surface(
    shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor = MaterialTheme.colorScheme.onSurface
) {
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { it?.let(onPicked) }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.photo_title), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.photo_text), style = MaterialTheme.typography.bodyMedium)
        when (result) {
            null -> Unit
            PhotoTestResult.Unreadable -> Point(stringResource(R.string.photo_failed), good = false)
            is PhotoTestResult.Scanned -> {
                val scores = result.result.worst
                val blocked = result.result.blocked
                Point(
                    stringResource(if (blocked) R.string.photo_blocked else R.string.photo_allowed),
                    good = !blocked
                )
                Text(
                    stringResource(
                        R.string.photo_scores,
                        (scores.explicit * 100).toInt(), (scores.sexy * 100).toInt()
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        MainButton(stringResource(R.string.test_photo), enabled = enabled) {
            picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
        }
    }
}
