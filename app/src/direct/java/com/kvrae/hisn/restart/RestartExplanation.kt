package com.kvrae.hisn.restart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.common.Point
import kotlinx.coroutines.delay

/** Nothing tells us when the permission is given, so look again while this is on the screen. */
@Composable
fun RestartExplanation() {
    val context = LocalContext.current
    val allowed by produceState(SecureSettingsRestart.isAllowed(context)) {
        while (true) {
            delay(CHECK_EVERY_MS)
            value = SecureSettingsRestart.isAllowed(context)
        }
    }
    if (allowed) return Point(stringResource(R.string.restart_on))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Point(stringResource(R.string.break_manual), good = false)
        Text(stringResource(R.string.restart_how), style = MaterialTheme.typography.bodyMedium)
        SelectionContainer {
            Text(
                "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr
                )
            )
        }
        Text(
            stringResource(R.string.restart_limits), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private const val CHECK_EVERY_MS = 2_000L
