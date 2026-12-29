package com.kvrae.hisn.ui.waiting

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.opening.Dua
import com.kvrae.hisn.ui.opening.WrittenText
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.OnDeep

private const val PRAYERS = 5
private const val SHORTEST_MS = 1_800L
private const val LONGEST_MS = 3_000L

/**
 * A few prayers, one after another at the user's own pace, before protection becomes weaker. The button after
 * the last one says what it does and does it: with another question there, people stayed protected by mistake.
 */
@Composable
fun PrayersPage(confirm: String, onConfirm: () -> Unit, onKeep: () -> Unit) {
    // Not saved: whoever leaves the page starts again.
    val prayers = remember { Dua.entries.shuffled().take(PRAYERS) }
    var prayed by remember { mutableIntStateOf(0) }
    var written by remember(prayed) { mutableStateOf(false) }
    val last = prayed == PRAYERS - 1
    StepsPage(
        prayed, PRAYERS, confirm, onConfirm, onKeep,
        next = {
            Next(if (last) confirm else stringResource(R.string.next), written) {
                if (last) onConfirm() else prayed++
            }
        }
    ) { prayers.getOrNull(prayed)?.let { prayer -> Prayer(prayer) { written = true } } }
}

/** Keeps its place while the prayer is still being written. */
@Composable
private fun Next(label: String, written: Boolean, onNext: () -> Unit) {
    val alpha by animateFloatAsState(if (written) 1f else 0f, label = "next")
    OutlinedButton(
        onNext, Modifier.fillMaxWidth().alpha(alpha).then(if (written) Modifier else Modifier.clearAndSetSemantics {}),
        enabled = written, border = BorderStroke(1.dp, OnDeep.copy(alpha = .5f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White, disabledContentColor = Color.White)
    ) { Text(label) }
}

@Composable
private fun Prayer(dua: Dua, onWritten: () -> Unit) {
    val text = stringResource(dua.text)
    val written = remember(dua) { Animatable(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(dua) {
        // Only written while it can be seen.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (written.value < 1f) {
                written.snapTo(0f)
                written.animateTo(1f, tween(timeFor(text), easing = LinearEasing))
            }
            onWritten()
        }
    }
    WrittenText(text, { written.value }, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
    Text(stringResource(dua.source), color = Dawn, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
}

private fun timeFor(text: String) =
    (900L + 30L * text.count(Char::isLetter)).coerceIn(SHORTEST_MS, LONGEST_MS).toInt()
