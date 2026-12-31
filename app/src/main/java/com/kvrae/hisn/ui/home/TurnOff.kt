package com.kvrae.hisn.ui.home

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.waiting.hours

@Composable
fun TurnOff(waitHours: Int, onTurnOff: () -> Unit, onStopPage: () -> Unit, modifier: Modifier) {
    var asking by rememberSaveable { mutableStateOf(false) }
    TextButton({ if (waitHours == 0) onStopPage() else asking = true }, modifier) {
        Text(stringResource(R.string.turn_off), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (asking) TurnOffQuestion(waitHours, onKeep = { asking = false }) { asking = false; onTurnOff() }
}

/** Reminds of the waiting time before it starts. */
@Composable
fun TurnOffQuestion(waitHours: Int, onKeep: () -> Unit, onTurnOff: () -> Unit) = AlertDialog(
    onDismissRequest = onKeep,
    title = { Text(stringResource(R.string.turn_off_question)) },
    text = { Text(stringResource(R.string.turn_off_wait, hours(waitHours))) },
    confirmButton = { Button(onKeep) { Text(stringResource(R.string.stay_protected)) } },
    dismissButton = { TextButton(onTurnOff) { Text(stringResource(R.string.turn_off)) } }
)
