package com.kvrae.hisn.ui.waiting

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.waiting.Choice
import com.kvrae.hisn.domain.waiting.WaitingChange
import com.kvrae.hisn.ui.common.Arch
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep

/**
 * What will become weaker, and when. Staying protected is the easy way out. Nobody is stuck: a few prayers
 * end the wait, or a hundred istighfar for those who switched the prayers off.
 */
@Composable
fun WaitingPage(
    waiting: List<WaitingChange>, now: Long, prayersEndWait: Boolean,
    onKeepAll: () -> Unit, onCancel: (WaitingChange) -> Unit, onAllow: () -> Unit, onBack: () -> Unit,
) = CalmPage(
    stringResource(R.string.waiting_text), onKeepAll, onBack,
    goOn = stringResource(if (prayersEndWait) R.string.wait_end_now else R.string.wait_end_istighfar),
    steps = {
        val stops = waiting.any { it.choice == Choice.PROTECTION }
        val confirm = stringResource(if (stops) R.string.turn_off else R.string.wait_end_now)
        if (prayersEndWait) PrayersPage(confirm, onAllow, onKeepAll)
        else IstighfarPage(confirm, onAllow, onKeepAll)
    }
) { waiting.forEach { change -> Waiting(change, now) { onCancel(change) } } }

/** Without a waiting time, stopping still takes a few prayers. Leaving the page changes nothing. */
@Composable
fun StopPage(onStop: () -> Unit, onKeep: () -> Unit) = CalmPage(
    stringResource(R.string.stop_text), onKeep, onKeep,
    goOn = stringResource(R.string.turn_off),
    steps = { PrayersPage(stringResource(R.string.turn_off), onStop, onKeep) }
) {}

/** A calm moment between wanting something and getting it, after some [steps]. */
@Composable
private fun CalmPage(
    text: String, onKeep: () -> Unit, onBack: () -> Unit,
    goOn: String, steps: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit,
) {
    var going by rememberSaveable { mutableStateOf(false) }
    if (going) {
        BackHandler { going = false }
        steps()
    } else Calm(text, onKeep, onBack, goOn, { going = true }, content)
}

@Composable
private fun Calm(
    text: String, onKeep: () -> Unit, onBack: () -> Unit,
    goOn: String, onGoOn: () -> Unit, content: @Composable ColumnScope.() -> Unit,
) = Column(
    Modifier.fillMaxSize().background(Deep).statusBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp).padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
) {
    IconButton(onBack, Modifier.padding(top = 8.dp).offset(x = (-12).dp)) {
        Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back), tint = Color.White)
    }
    Arch(.3f, Modifier.fillMaxWidth().height(172.dp), from = 1f)
    Text(
        stringResource(R.string.waiting_title), Modifier.fillMaxWidth().semantics { heading() },
        color = Color.White, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center
    )
    Text(
        text, Modifier.fillMaxWidth(),
        color = OnDeep, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
    )
    content()
    MainButton(stringResource(R.string.waiting_keep), bright = true, onClick = onKeep)
    TextButton(onGoOn, Modifier.fillMaxWidth()) { Text(goOn, color = OnDeep) }
}

@Composable
private fun Waiting(change: WaitingChange, now: Long, onCancel: () -> Unit) = Surface(
    shape = MaterialTheme.shapes.large, color = Color.White.copy(alpha = .08f), contentColor = Color.White
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(change.describe(), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.waiting_when, change.moment(), timeLeft(change.readyAt - now)),
                style = MaterialTheme.typography.bodySmall, color = OnDeep
            )
        }
        TextButton(onCancel) { Text(stringResource(R.string.waiting_cancel), color = Dawn) }
    }
}
