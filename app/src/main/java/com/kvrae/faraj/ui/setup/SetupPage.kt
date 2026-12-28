package com.kvrae.faraj.ui.setup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.faraj.R
import com.kvrae.faraj.domain.setup.SetupStep
import com.kvrae.faraj.ui.common.Arch
import com.kvrae.faraj.ui.common.MainButton
import com.kvrae.faraj.ui.common.Note
import com.kvrae.faraj.ui.common.Page

/**
 * One permission per page: why, where to tap, and what Android will say. Steps Android lets us check
 * advance by themselves once granted. It can't tell us about autostart and battery settings, so the
 * user confirms those.
 */
@Composable
fun SetupPage(
    step: SetupStep, number: Int, total: Int,
    onOpen: () -> Unit, onConfirm: () -> Unit, onClose: () -> Unit,
) = Surface {
    BackHandler(onBack = onClose)
    var opened by rememberSaveable(step) { mutableStateOf(false) }
    val confirming = opened && step.confirmedByUser
    val open = {
        opened = true
        onOpen()
    }
    Column {
        Page(stringResource(step.title), stringResource(step.why), Modifier.weight(1f), onClose) {
            Text(
                stringResource(R.string.setup_progress, number, total),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinearProgressIndicator({ number.toFloat() / total }, Modifier.fillMaxWidth())
            // The doors open a little further with every step.
            if (step == SetupStep.ACCESSIBILITY) SettingsPicture()
            else Arch(number.toFloat() / total, Modifier.fillMaxWidth().height(200.dp))
            step.how?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
            step.warning?.let { Note(stringResource(it), problem = true) }
        }
        Column(
            Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (confirming) Text(
                stringResource(R.string.setup_confirm_question),
                style = MaterialTheme.typography.titleSmall
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (confirming) {
                    TextButton(open) { Text(stringResource(R.string.setup_open_again)) }
                    MainButton(stringResource(R.string.setup_done), Modifier.weight(1f), onClick = onConfirm)
                } else {
                    TextButton(onClose) { Text(stringResource(R.string.setup_later)) }
                    MainButton(stringResource(step.action), Modifier.weight(1f), onClick = open)
                }
            }
        }
    }
}
