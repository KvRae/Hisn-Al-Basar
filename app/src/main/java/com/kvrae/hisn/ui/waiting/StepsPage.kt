package com.kvrae.hisn.ui.waiting

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep

/**
 * Something to do [of] times between wanting to weaken protection and doing it. The user can stay protected
 * at any moment. If [step] leads to the end, the user decides there again, as counted taps come fast.
 */
@Composable
fun StepsPage(
    done: Int, of: Int, confirm: String, onConfirm: () -> Unit, onKeep: () -> Unit,
    next: @Composable () -> Unit = {}, step: @Composable () -> Unit,
) = Column(
    Modifier.fillMaxSize().background(Deep).systemBarsPadding().padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
) {
    LinearProgressIndicator(
        progress = { done / of.toFloat() }, Modifier.fillMaxWidth(),
        color = Dawn, trackColor = Color.White.copy(alpha = .15f), drawStopIndicator = {}
    )
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) { if (done < of) step() else Decide() }
    // Not where the last button appears, so that a double tap can't decide anything.
    if (done < of) next()
    MainButton(stringResource(R.string.waiting_keep), bright = true, onClick = onKeep)
    // Keeps its place from the start, so that the other button doesn't move under a finger.
    Column(Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        if (done >= of) OutlinedButton(
            onConfirm, Modifier.fillMaxWidth(), border = BorderStroke(1.dp, OnDeep.copy(alpha = .5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
        ) { Text(confirm) }
    }
}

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
