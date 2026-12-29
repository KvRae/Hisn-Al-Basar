package com.kvrae.hisn.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.dashboard.DashboardViewModel
import com.kvrae.hisn.ui.disclosure.Disclosure
import com.kvrae.hisn.ui.disclosure.TextDisclosure
import com.kvrae.hisn.ui.opening.WrittenPage
import com.kvrae.hisn.ui.welcome.Welcome

/** When [opening], the verse the app is built on (24:30) first, then the app. */
@Composable
fun HisnScreen(opening: Boolean, viewModel: DashboardViewModel = viewModel()) {
    var showVerse by rememberSaveable { mutableStateOf(opening) }
    Crossfade(showVerse, animationSpec = tween(500)) { verse ->
        if (verse) {
            StatusBarIcons(onDark = true)
            WrittenPage(R.string.verse, R.string.verse_source, afterSplash = true) { showVerse = false }
        } else AppOrWelcome(viewModel)
    }
}

/** The app, or the welcome and disclosure as long as the user hasn't agreed to it. */
@Composable
private fun AppOrWelcome(viewModel: DashboardViewModel) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var welcomed by rememberSaveable { mutableStateOf(false) }
    if (state.settings.consented && state.settings.readText == null) {
        StatusBarIcons(onDark = false)
        Surface {
            TextDisclosure({ viewModel.answerTextDisclosure(true) }, { viewModel.answerTextDisclosure(false) })
        }
    } else if (state.settings.consented) MainScreens(state, viewModel)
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
