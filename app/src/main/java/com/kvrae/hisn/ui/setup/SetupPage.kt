package com.kvrae.hisn.ui.setup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.kvrae.hisn.domain.setup.Unlocking
import com.kvrae.hisn.setup.SetupScreens
import com.kvrae.hisn.setup.guideFor
import com.kvrae.hisn.setup.inSentence
import com.kvrae.hisn.setup.isFromFile
import com.kvrae.hisn.setup.nameOfAccessibility
import com.kvrae.hisn.ui.common.Arch
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.Note
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Progress
import com.kvrae.hisn.ui.common.ProgressBar
import com.kvrae.hisn.ui.strength.GrowingCastle
import com.kvrae.hisn.ui.theme.Deep

/**
 * One permission per page: why, where to tap, and what Android will say. Steps the phone lets us check
 * advance by themselves once granted. Where it doesn't, such as autostart on some phones, the user
 * confirms it ([byWord]). Phones apply some switches a moment late, so after coming back, [onCheck] looks again and
 * again for a while, and the button says so.
 */
@Composable
fun SetupPage(
    step: SetupStep, progress: Progress?, strength: Float, byWord: Boolean,
    onOpen: () -> Unit, onCheck: () -> Unit, onConfirm: () -> Unit, onClose: () -> Unit,
) = Surface {
    BackHandler(onBack = onClose)
    var opened by rememberSaveable(step) { mutableStateOf(false) }
    val context = LocalContext.current
    val fromFile = remember(context) { step == SetupStep.ACCESSIBILITY && isFromFile(context) }
    var sawAppInfo by rememberSaveable(step) { mutableStateOf(false) }
    var returns by rememberSaveable(step) { mutableIntStateOf(0) }
    val cameBack = returns > 0
    LifecycleResumeEffect(step) {
        if (opened) returns++
        onPauseOrDispose {}
    }
    val checking = isChecking(step, byWord, returns, onCheck)
    val confirming = opened && byWord
    val unlocking = Unlocking.next(fromFile, cameBack, sawAppInfo)
    val open = {
        opened = true
        sawAppInfo = false
        onOpen()
    }
    val taps = remember(context, step) { guideFor(step, context) }
    var guided by rememberSaveable(step) { mutableStateOf(false) }
    if (guided) return@Surface GuidePage(step, taps, checking, open) { guided = false }
    Column {
        val isLocked = unlocking == Unlocking.UNLOCK
        Page(
            stringResource(if (isLocked) R.string.unlock_title else step.title),
            stringResource(if (isLocked) R.string.unlock_why else step.why), Modifier.weight(1f), onClose
        ) {
            progress?.let { ProgressBar(it) }
            unlocking?.let { UnlockHelp(it) }
            if (isLocked) return@Page
            if (step == SetupStep.ACCESSIBILITY && cameBack) {
                Note(stringResource(R.string.way_search, inSentence(remember(context) { nameOfAccessibility(context) })))
            }
            when {
                step == SetupStep.ACCESSIBILITY -> SettingsPicture()
                step.required -> Arch(.5f, Modifier.fillMaxWidth().height(200.dp))
                // It grows on Home, once this layer is added.
                else -> Surface(shape = MaterialTheme.shapes.large, color = Deep) {
                    GrowingCastle({ strength }, Modifier.fillMaxWidth().height(200.dp).padding(vertical = 12.dp))
                }
            }
            step.how?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
            step.warning?.let { Note(stringResource(it), problem = true) }
        }
        Column(
            Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (cameBack && !checking && taps.isNotEmpty()) {
                if (!confirming) Text(stringResource(R.string.guide_offer), style = MaterialTheme.typography.titleSmall)
                TextButton({ guided = true }) { Text(stringResource(R.string.guide_show)) }
            }
            if (confirming) Text(
                stringResource(R.string.setup_confirm_question),
                style = MaterialTheme.typography.titleSmall
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isLocked) {
                    // Whoever came back for another reason can go on without unlocking anything.
                    TextButton(open) { Text(stringResource(R.string.unlock_not_refused)) }
                    MainButton(stringResource(R.string.app_info), Modifier.weight(1f)) {
                        sawAppInfo = true
                        SetupScreens.openAppInfo(context)
                    }
                } else if (confirming) {
                    TextButton(open) { Text(stringResource(R.string.setup_open_again)) }
                    MainButton(stringResource(R.string.setup_done), Modifier.weight(1f), onClick = onConfirm)
                } else {
                    TextButton(onClose) { Text(stringResource(R.string.setup_later)) }
                    MainButton(
                        stringResource(if (checking) R.string.setup_checking else step.action), Modifier.weight(1f),
                        busy = checking, onClick = open
                    )
                }
            }
        }
    }
}
