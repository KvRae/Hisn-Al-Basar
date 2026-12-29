package com.kvrae.hisn.ui.setup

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.setup.SetupStep
import com.kvrae.hisn.setup.mayBeRestricted
import com.kvrae.hisn.ui.common.Arch
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.Note
import com.kvrae.hisn.ui.common.Page

/**
 * One permission per page: why, where to tap, and what Android will say. Steps the phone lets us check
 * advance by themselves once granted. Where it doesn't, such as autostart on some phones, the user
 * confirms it ([byWord]).
 */
@Composable
fun SetupPage(
    step: SetupStep, number: Int, total: Int, byWord: Boolean,
    onOpen: () -> Unit, onConfirm: () -> Unit, onClose: () -> Unit,
) = Surface {
    BackHandler(onBack = onClose)
    var opened by rememberSaveable(step) { mutableStateOf(false) }
    val context = LocalContext.current
    val restricted = remember(context) { mayBeRestricted(context) }
    var cameBack by rememberSaveable(step) { mutableStateOf(false) }
    LifecycleResumeEffect(step) {
        if (opened) cameBack = true
        onPauseOrDispose {}
    }
    val confirming = opened && byWord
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
            if (step == SetupStep.ACCESSIBILITY && cameBack && restricted) RestrictedHelp()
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
