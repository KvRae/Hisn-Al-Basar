package com.kvrae.hisn.ui.waiting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.OnDeep

/** A way out, but only with patience: a large area to tap, and time to think again. */
@Composable
fun Taps(count: Int, explanation: String, onTap: () -> Unit) = Surface(
    onTap, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
    color = Color.White.copy(alpha = .08f), contentColor = Color.White
) {
    Column(
        Modifier.height(188.dp).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("${WaitingTime.TAPS - count}", style = MaterialTheme.typography.headlineLarge)
        LinearProgressIndicator(
            progress = { count / WaitingTime.TAPS.toFloat() }, Modifier.fillMaxWidth(),
            color = Dawn, trackColor = Color.White.copy(alpha = .15f), drawStopIndicator = {}
        )
        Text(
            thought(count)?.let { stringResource(it) } ?: explanation, Modifier.fillMaxWidth(), color = OnDeep,
            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, minLines = 2
        )
    }
}

private fun thought(count: Int) = when {
    count == 0 -> null
    count < 25 -> R.string.taps_1
    count < 50 -> R.string.taps_2
    count < 75 -> R.string.taps_3
    else -> R.string.taps_4
}
