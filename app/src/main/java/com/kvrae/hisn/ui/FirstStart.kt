package com.kvrae.hisn.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.ui.dashboard.DashboardViewModel
import com.kvrae.hisn.ui.disclosure.Disclosure
import com.kvrae.hisn.ui.welcome.Welcome

/** Only what has to come before protection starts. Everything else is a layer that can be added later, on Home. */
@Composable
fun FirstStart(settings: Settings, viewModel: DashboardViewModel) {
    var asking by rememberSaveable { mutableStateOf(false) }
    val back = { asking = false }
    StatusBarIcons(onDark = !asking)
    BackHandler(asking, back)
    AnimatedContent(asking, transitionSpec = { pageWay(targetState) }, label = "step") { shown ->
        if (!shown) Welcome(settings.language, viewModel::setLanguage) { asking = true }
        // Whoever says no stays in the app and is not checked. AppGallery forbids closing it on them.
        else Surface { Disclosure(onAccept = viewModel::acceptDisclosure, onDecline = back, onBack = back) }
    }
}
