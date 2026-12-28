package com.kvrae.faraj.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kvrae.faraj.ui.dashboard.DashboardViewModel
import com.kvrae.faraj.ui.disclosure.Disclosure
import com.kvrae.faraj.ui.welcome.Welcome

/** The app, or the welcome and disclosure as long as the user hasn't agreed to it. */
@Composable
fun FarajScreen(viewModel: DashboardViewModel = viewModel()) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var welcomed by rememberSaveable { mutableStateOf(false) }
    if (state.settings.consented) MainScreens(state, viewModel)
    else {
        StatusBarIcons(onDark = !welcomed)
        BackHandler(welcomed) { welcomed = false }
        AnimatedContent(welcomed) { explaining ->
            if (!explaining) Welcome(state.settings.language, viewModel::setLanguage) { welcomed = true }
            else Surface {
                Disclosure(
                    onAccept = viewModel::acceptDisclosure,
                    onDecline = { (context as? Activity)?.finish() },
                    onBack = { welcomed = false },
                )
            }
        }
    }
}
