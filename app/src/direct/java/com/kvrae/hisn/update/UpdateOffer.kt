package com.kvrae.hisn.update

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.hisn.R
import com.kvrae.hisn.data.settings.SettingsStore
import com.kvrae.hisn.ui.common.openInBrowser

/** Looks for a new version whenever Hisn is opened, at most once a day, and leads through the update. */
@Composable
fun UpdateOffer(updates: GithubUpdate) {
    val context = LocalContext.current
    val state by updates.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        updates.onVisible(context)
        onPauseOrDispose { updates.onHidden() }
    }
    val close = { updates.close(context) }
    when (val now = state) {
        is UpdateState.Offered -> Question(now.release, { updates.update(context, now.release) }, close)
        is UpdateState.Downloading -> Progress(now, close)
        is UpdateState.Failed -> Failure(now.problem, { context.openInBrowser(PAGE); close() }, close)
        else -> Unit
    }
}

@Composable
private fun Question(release: Release, onUpdate: () -> Unit, onLater: () -> Unit) {
    val context = LocalContext.current
    val settings by SettingsStore.get(context).settings.collectAsStateWithLifecycle()
    val notes = release.notesIn(settings.language)
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text(stringResource(R.string.update_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                val size = Formatter.formatShortFileSize(context, release.size)
                Text(stringResource(R.string.update_version, release.version, size))
                if (notes.isNotEmpty()) Text(notes, style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.update_android_asks), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { Button(onUpdate) { Text(stringResource(R.string.update_now)) } },
        dismissButton = { TextButton(onLater) { Text(stringResource(R.string.update_later)) } }
    )
}

@Composable
private fun Progress(state: UpdateState.Downloading, onStop: () -> Unit) = AlertDialog(
    onDismissRequest = {},
    // A tap beside it would throw away what has arrived.
    properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = false),
    title = { Text(stringResource(R.string.update_downloading)) },
    text = { LinearProgressIndicator({ state.part }, Modifier.fillMaxWidth()) },
    confirmButton = { TextButton(onStop) { Text(stringResource(R.string.update_stop)) } }
)

@Composable
private fun Failure(problem: Problem, onBrowser: () -> Unit, onClose: () -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(stringResource(R.string.update_failed)) },
    text = {
        Text(
            stringResource(
                when (problem) {
                    Problem.UNKNOWN -> R.string.update_failed_text
                    Problem.NO_SPACE -> R.string.update_no_space
                    Problem.OTHER_KEY -> R.string.update_other_key
                    Problem.OTHER_PHONE -> R.string.update_other_phone
                }
            )
        )
    },
    // The file from the browser would fail for the same reason.
    confirmButton = { if (problem == Problem.UNKNOWN) Button(onBrowser) { Text(stringResource(R.string.update_browser)) } },
    dismissButton = { TextButton(onClose) { Text(stringResource(R.string.update_later)) } }
)

private const val PAGE = "https://github.com/KvRae/hisn-al-basar-website/releases/latest"
