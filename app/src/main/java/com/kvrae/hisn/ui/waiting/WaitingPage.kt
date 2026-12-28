package com.kvrae.hisn.ui.waiting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.remember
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
import com.kvrae.hisn.data.waiting.PinResult
import com.kvrae.hisn.domain.waiting.PinRules
import com.kvrae.hisn.domain.waiting.WaitingChange
import com.kvrae.hisn.ui.common.Arch
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep

/** A calm moment between wanting something and getting it. Staying protected is the easy way out. */
@Composable
fun WaitingPage(
    waiting: List<WaitingChange>, now: Long, hasPerson: Boolean, answer: PinResult?,
    onKeepAll: () -> Unit, onCancel: (WaitingChange) -> Unit, onUnlock: (String) -> Unit, onBack: () -> Unit,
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
        stringResource(R.string.waiting_text), Modifier.fillMaxWidth(),
        color = OnDeep, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
    )
    waiting.forEach { change -> Waiting(change, now) { onCancel(change) } }
    MainButton(stringResource(R.string.waiting_keep), bright = true, onClick = onKeepAll)
    if (hasPerson) Unlock(answer, onUnlock)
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

@Composable
private fun Unlock(answer: PinResult?, onUnlock: (String) -> Unit) = Surface(
    shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface
) {
    var pin by remember { mutableStateOf("") }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.unlock_title), style = MaterialTheme.typography.titleSmall)
        val error = when (answer) {
            PinResult.WRONG -> stringResource(R.string.pin_wrong)
            PinResult.TOO_MANY_TRIES -> stringResource(R.string.pin_too_many)
            else -> null
        }
        PinField(pin, stringResource(R.string.pin), error) { pin = it }
        MainButton(stringResource(R.string.unlock), enabled = PinRules.isValid(pin)) {
            onUnlock(pin)
            pin = ""
        }
    }
}
