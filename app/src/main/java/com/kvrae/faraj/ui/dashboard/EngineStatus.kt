package com.kvrae.faraj.ui.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import com.kvrae.faraj.R
import com.kvrae.faraj.domain.detection.EngineState

/** Says whether the detection model works, and how to fix it if not. */
@Composable
fun EngineStatus(engine: EngineState, onUpdate: () -> Unit) = when (engine) {
    EngineState.Idle, EngineState.Loading -> Text(stringResource(R.string.model_loading))
    is EngineState.Ready -> Text(stringResource(R.string.model_ready, engine.accelerator))
    is EngineState.Failed -> Column {
        Text(
            stringResource(R.string.model_missing_body),
            color = MaterialTheme.colorScheme.error
        )
        // Google writes this in English, also when the app is in Arabic.
        Text(
            engine.message,
            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content)
        )
        Button(onUpdate) { Text(stringResource(R.string.update_play_services)) }
    }
}
