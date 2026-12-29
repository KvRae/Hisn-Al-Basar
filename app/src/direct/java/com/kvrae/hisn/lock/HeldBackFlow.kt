package com.kvrae.hisn.lock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.guard.WaitKeeper
import com.kvrae.hisn.ui.common.Arch
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.home.TurnOffQuestion
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep
import com.kvrae.hisn.ui.waiting.StopPage
import com.kvrae.hisn.ui.waiting.WaitViewModel
import com.kvrae.hisn.ui.waiting.WaitingPage
import kotlinx.coroutines.delay

/** The explanation, and turning protection off in the same steps as on Home. */
@Composable
fun HeldBackFlow(settings: Settings, onClose: () -> Unit, onOpen: () -> Unit) {
    val context = LocalContext.current
    var stopping by rememberSaveable { mutableStateOf(false) }
    val stay = { stopping = false }
    BackHandler(stopping, stay)
    when (LockRule.wayOut(settings, stopping)) {
        WayOut.PRAYERS -> StopPage(onStop = { WaitKeeper.turnOff(context) }, onKeep = stay)
        WayOut.WAITING -> Waiting(settings, stay)
        WayOut.QUESTION -> {
            HeldBack(onClose, {}, onOpen)
            TurnOffQuestion(settings.waitHours, onKeep = stay) { WaitKeeper.turnOff(context) }
        }
        null -> HeldBack(onClose, { stopping = true }, onOpen)
    }
}

@Composable
private fun Waiting(settings: Settings, onStay: () -> Unit) {
    val wait: WaitViewModel = viewModel()
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(TICK_MS)
            value = System.currentTimeMillis()
        }
    }
    WaitingPage(
        settings.waiting, now, settings.prayersEndWait,
        onKeepAll = { wait.cancelAll(); onStay() }, onCancel = { wait.cancel(it); onStay() },
        onAllow = wait::allowNow, onBack = onStay,
    )
}

@Composable
private fun HeldBack(onKeep: () -> Unit, onTurnOff: () -> Unit, onOpen: () -> Unit) = Column(
    Modifier.fillMaxSize().background(Deep).systemBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
) {
    Arch(.3f, Modifier.fillMaxWidth().height(172.dp), from = 1f)
    Text(
        stringResource(R.string.lock_held_title), Modifier.fillMaxWidth().semantics { heading() },
        color = Color.White, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center
    )
    for (text in listOf(R.string.lock_held, R.string.lock_held_out)) Text(
        stringResource(text), Modifier.fillMaxWidth(),
        color = OnDeep, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
    )
    MainButton(stringResource(R.string.waiting_keep), bright = true, onClick = onKeep)
    Column {
        for ((label, onClick) in listOf(R.string.turn_off to onTurnOff, R.string.lock_open_hisn to onOpen))
            TextButton(onClick, Modifier.fillMaxWidth()) { Text(stringResource(label), color = OnDeep) }
    }
}

private const val TICK_MS = 5_000L
