package com.kvrae.hisn.ui.setup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.setup.SetupStep
import com.kvrae.hisn.setup.GuideTap
import com.kvrae.hisn.setup.SetupScreens
import com.kvrae.hisn.setup.inSentence
import com.kvrae.hisn.setup.isHuawei
import com.kvrae.hisn.setup.nameOfBatteryList
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.Note
import com.kvrae.hisn.ui.common.Page

/** For whoever came back from the settings without success: every tap of the way, and what to do if it looks different. */
@Composable
fun GuidePage(step: SetupStep, taps: List<GuideTap>, checking: Boolean, onOpen: () -> Unit, onBack: () -> Unit) = Column {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    Page(stringResource(R.string.guide_title), stringResource(R.string.guide_text), Modifier.weight(1f), onBack) {
        TapsPicture(taps)
        if (step == SetupStep.BATTERY) {
            Note(stringResource(R.string.guide_different))
            if (isHuawei) Note(stringResource(R.string.guide_huawei))
            Small(stringResource(R.string.way_search, inSentence(remember(context) { nameOfBatteryList(context) })))
        }
        Small(stringResource(R.string.guide_can_wait))
    }
    Column(
        Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (step == SetupStep.BATTERY && !SetupScreens.isAppInfoClosed(context)) {
            TextButton({ SetupScreens.openAppInfo(context) }, enabled = !checking) {
                Text(stringResource(R.string.guide_app_info))
            }
        }
        MainButton(
            stringResource(if (checking) R.string.setup_checking else R.string.open_settings), busy = checking, onClick = onOpen
        )
    }
}

@Composable
private fun TapsPicture(taps: List<GuideTap>) = Surface(
    Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
) {
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        taps.forEachIndexed { index, tap ->
            Tap(index + 1) {
                if (tap.kind == GuideTap.Kind.APP) HisnIcon()
                Name(tap.text)
                if (tap.kind == GuideTap.Kind.SWITCH) {
                    Switch(checked = true, onCheckedChange = null, Modifier.clearAndSetSemantics {})
                }
            }
        }
        Tap(taps.size + 1) { Name(stringResource(R.string.unlock_back)) }
    }
}
