package com.kvrae.hisn.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kvrae.hisn.ui.dashboard.DashboardViewModel
import com.kvrae.hisn.ui.disclosure.TextDisclosure
import com.kvrae.hisn.ui.leaving.LeaveFlow
import com.kvrae.hisn.ui.opening.Opening

/**
 * When [opening], the story of the app with its verse (24:30) first, or only the logo if it was told before. Then the app. [leaving]: the user chose the
 * page before uninstalling in the menu of the app's icon.
 */
@Composable
fun HisnScreen(opening: Boolean, leaving: Boolean, viewModel: DashboardViewModel = viewModel()) {
    var opened by rememberSaveable { mutableStateOf(!opening) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val brief = remember { state.settings.storyTold }
    val tell = { viewModel.update { it.copy(storyTold = true) }; opened = true }
    Opening(!opened, brief, onOpened = tell) { AppOrWelcome(leaving, viewModel) }
}

/** The app, or the first start as long as the user hasn't agreed to it. */
@Composable
private fun AppOrWelcome(leavingAtFirst: Boolean, viewModel: DashboardViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var leaving by rememberSaveable { mutableStateOf(leavingAtFirst) }
    var start by rememberSaveable { mutableStateOf(Place.HOME) }
    if (leaving) {
        StatusBarIcons(onDark = true)
        LeaveFlow(state.settings, onTurnOff = { viewModel.setProtection(false) }) { start = it; leaving = false }
    } else if (state.settings.consented && state.settings.readText == null) {
        StatusBarIcons(onDark = false)
        Surface {
            TextDisclosure({ viewModel.answerTextDisclosure(true) }, { viewModel.answerTextDisclosure(false) })
        }
    } else if (state.settings.consented) MainScreens(state, viewModel, start) { leaving = true }
    else FirstStart(state.settings, viewModel)
}
