package com.kvrae.hisn.ui.waiting

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.opening.Dua
import com.kvrae.hisn.ui.opening.WrittenText
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep
import kotlinx.coroutines.delay

private const val PRAYERS = 5
private const val SHORTEST_MS = 3_000L
private const val LONGEST_MS = 5_000L

/** This part of the time goes into writing a prayer, the rest into reading it. */
private const val WRITING = .6f

/**
 * Prayers, one after another, between wanting to weaken protection and doing it. Nothing happens by
 * itself at the end: the user decides again, and can stay protected at any moment.
 */
@Composable
fun PrayersPage(confirm: String, onConfirm: () -> Unit, onKeep: () -> Unit) = Column(
    Modifier.fillMaxSize().background(Deep).systemBarsPadding().padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
) {
    // Not saved: whoever leaves the page starts again.
    val prayers = remember { Dua.entries.shuffled().take(PRAYERS) }
    var prayed by remember { mutableIntStateOf(0) }
    LinearProgressIndicator(
        progress = { prayed / PRAYERS.toFloat() }, Modifier.fillMaxWidth(),
        color = Dawn, trackColor = Color.White.copy(alpha = .15f), drawStopIndicator = {}
    )
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val prayer = prayers.getOrNull(prayed)
        if (prayer != null) Prayer(prayer) { prayed++ } else Decide()
    }
    MainButton(stringResource(R.string.waiting_keep), bright = true, onClick = onKeep)
    // Keeps its place from the start, so that the other button doesn't move under a finger.
    Column(Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        if (prayed == PRAYERS) TextButton(onConfirm, Modifier.fillMaxWidth()) { Text(confirm, color = OnDeep) }
    }
}

@Composable
private fun Prayer(dua: Dua, onDone: () -> Unit) {
    val text = stringResource(dua.text)
    val written = remember(dua) { Animatable(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(dua) {
        // Time only counts while the prayer can be seen.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val time = timeFor(text)
            val writing = (time * WRITING).toLong()
            written.snapTo(0f)
            written.animateTo(1f, tween(writing.toInt(), easing = LinearEasing))
            delay(time - writing)
            onDone()
        }
    }
    WrittenText(text, { written.value }, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
    Text(stringResource(dua.source), color = Dawn, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
}

private fun timeFor(text: String) =
    (1_500L + 50L * text.count(Char::isLetter)).coerceIn(SHORTEST_MS, LONGEST_MS)

@Composable
private fun Decide() {
    Text(
        stringResource(R.string.prayers_done_title), color = Color.White,
        style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center
    )
    Text(
        stringResource(R.string.prayers_done_text), color = OnDeep,
        style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
    )
}
