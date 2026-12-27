package com.kvrae.faraj.ui.dashboard

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kvrae.faraj.R

/** Lets the user try the detection on one of their own photos. */
@Composable
fun PhotoTest(result: PhotoTestResult?, enabled: Boolean, onPicked: (Uri) -> Unit) {
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { it?.let(onPicked) }
    Column {
        OutlinedButton(
            onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            enabled = enabled
        ) { Text(stringResource(R.string.test_photo)) }
        when (result) {
            null -> Unit
            PhotoTestResult.Unreadable -> Text(stringResource(R.string.photo_failed))
            is PhotoTestResult.Scanned -> ResultText(result.result)
        }
    }
}
