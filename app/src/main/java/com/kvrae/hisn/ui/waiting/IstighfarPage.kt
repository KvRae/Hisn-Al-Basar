package com.kvrae.hisn.ui.waiting

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.opening.WrittenText
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.OnDeep

private const val TIMES = 100

/** Saying it takes at least this long, so quicker taps don't count. */
private const val SHORTEST_MS = 500L

/** Asking God's forgiveness a hundred times, one tap each, ends the wait when the short prayers are switched off. */
@Composable
fun IstighfarPage(confirm: String, onConfirm: () -> Unit, onKeep: () -> Unit) {
    var said by rememberSaveable { mutableIntStateOf(0) }
    var last by remember { mutableLongStateOf(0L) }
    val haptics = LocalHapticFeedback.current
    StepsPage(said, TIMES, confirm, onConfirm, onKeep) {
        Istighfar(said) {
            val now = SystemClock.elapsedRealtime()
            if (now - last >= SHORTEST_MS) {
                last = now
                said++
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }
}

@Composable
private fun Istighfar(said: Int, onSaid: () -> Unit) {
    Surface(
        onSaid, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = Color.White.copy(alpha = .08f), contentColor = Color.White
    ) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 48.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            WrittenText(stringResource(R.string.istighfar), { 1f }, Modifier.fillMaxWidth())
            Text(
                stringResource(R.string.istighfar_count, said, TIMES),
                color = Dawn, style = MaterialTheme.typography.headlineMedium
            )
        }
    }
    Text(
        stringResource(R.string.istighfar_how), color = OnDeep,
        style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
    )
}
