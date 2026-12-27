package com.kvrae.faraj.ui.dashboard

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kvrae.faraj.R
import com.kvrae.faraj.data.detection.ScanEngine
import com.kvrae.faraj.data.photos.decodePhoto
import com.kvrae.faraj.domain.detection.ScanResult
import com.kvrae.faraj.domain.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Checks one photo through the same pipeline, without needing any permission. */
@Composable
fun PhotoTest(settings: Settings, ready: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<ScanResult?>(null) }
    var failed by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            result = null
            val bitmap = withContext(Dispatchers.IO) { decodePhoto(context, uri) }
            failed = bitmap == null
            if (bitmap != null) {
                result = ScanEngine.scan(bitmap, settings.strictness, settings.thorough)
            }
        }
    }
    Column {
        OutlinedButton(
            onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            enabled = ready
        ) { Text(stringResource(R.string.test_photo)) }
        result?.let { ResultText(it) }
        if (failed) Text(stringResource(R.string.photo_failed))
    }
}
