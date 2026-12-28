package com.kvrae.faraj.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.faraj.capture.ScreenCaptureService
import com.kvrae.faraj.domain.detection.EngineState
import com.kvrae.faraj.domain.setup.SetupStep
import com.kvrae.faraj.domain.setup.stepsFor
import com.kvrae.faraj.guard.ProtectionAlerts
import com.kvrae.faraj.setup.SetupScreens
import com.kvrae.faraj.setup.isXiaomi
import com.kvrae.faraj.ui.activity.ActivityPage
import com.kvrae.faraj.ui.activity.PhotoTest
import com.kvrae.faraj.ui.banking.BankingPage
import com.kvrae.faraj.ui.dashboard.DashboardState
import com.kvrae.faraj.ui.dashboard.DashboardViewModel
import com.kvrae.faraj.ui.home.Home
import com.kvrae.faraj.ui.home.Status
import com.kvrae.faraj.ui.people.PeoplePage
import com.kvrae.faraj.ui.permissions.PermissionsPage
import com.kvrae.faraj.ui.setup.SetupFlow
import com.kvrae.faraj.ui.sites.SitesPage
import com.kvrae.faraj.ui.sites.rememberSiteBlocking
import com.kvrae.faraj.ui.strictness.StrictnessPage

/** Everything after consent: three tabs, and one page for each thing that can be changed. */
@Composable
fun MainScreens(state: DashboardState, viewModel: DashboardViewModel) {
    val context = LocalContext.current
    val sites = rememberSiteBlocking()
    var place by rememberSaveable { mutableStateOf(Place.HOME) }
    val home = { place = Place.HOME }
    BackHandler(place != Place.HOME, home)

    var canNotify by remember { mutableStateOf(ProtectionAlerts.canNotify(context)) }
    LifecycleResumeEffect(Unit) {
        canNotify = ProtectionAlerts.canNotify(context)
        onPauseOrDispose {}
    }
    val steps = remember { stepsFor(ScreenCaptureService.isNeeded, isXiaomi) }
    val next = state.nextStep(steps, canNotify)
    // Android connects our service a moment after the app starts.
    val connecting = next == SetupStep.ACCESSIBILITY && ProtectionAlerts.isServiceOn(context)
    // Opens by itself right after consent and whenever protection can't work, then leads through the
    // optional steps too. Later on, a card on Home reminds of those.
    var showSetup by rememberSaveable { mutableStateOf(state.settings.enabled && next?.required == true && !connecting) }
    val settingUp = showSetup && next != null
    StatusBarIcons(onDark = place == Place.HOME && !settingUp)
    if (settingUp && next != null) return SetupFlow(
        step = next,
        steps = steps,
        onConfirm = { viewModel.update { it.copy(confirmedSteps = it.confirmedSteps + next.name) } },
        onNotificationsChanged = { canNotify = ProtectionAlerts.canNotify(context) },
        onClose = { showSetup = false },
    )

    Scaffold(
        bottomBar = { if (place.isTab) Tabs(place) { place = it } },
        contentWindowInsets = if (place.isTab) WindowInsets() else ScaffoldInsets
    ) { padding: PaddingValues ->
        AnimatedContent(
            place, Modifier.padding(padding),
            transitionSpec = { fadeIn() + slideInVertically { it / 24 } togetherWith fadeOut() }
        ) { shown ->
            Box {
                when (shown) {
                    Place.HOME -> Home(
                        state, if (connecting) null else next, sites.works, viewModel::setLanguage,
                        onFix = { status ->
                            when (status) {
                                Status.ON_BREAK -> SetupScreens.openAccessibility(context)
                                Status.MODEL_MISSING -> SetupScreens.openPlayServices(context)
                                else -> {
                                    viewModel.setProtection(true)
                                    showSetup = true
                                }
                            }
                        },
                        onSetup = { showSetup = true },
                        onTurnOff = { viewModel.setProtection(false) },
                        onOpen = { place = it },
                    )
                    Place.ACTIVITY -> {
                        val scans by viewModel.scans.collectAsStateWithLifecycle()
                        val photo by viewModel.photo.collectAsStateWithLifecycle()
                        ActivityPage(scans) {
                            PhotoTest(photo, state.engine is EngineState.Ready, viewModel::testPhoto)
                        }
                    }
                    Place.PERMISSIONS ->
                        PermissionsPage(state, steps, canNotify, sites.wanted) { place = Place.SITES }
                    Place.STRICTNESS -> StrictnessPage(state.settings, viewModel::update, home)
                    Place.PEOPLE -> PeoplePage(state.settings, viewModel::update, home)
                    Place.SITES -> SitesPage(sites, home)
                    Place.BANKING -> BankingPage(state, viewModel::startBreak, viewModel::update, home)
                }
            }
        }
    }
}

@Composable
private fun Tabs(current: Place, onOpen: (Place) -> Unit) = NavigationBar {
    Place.entries.filter { it.isTab }.forEach { tab ->
        NavigationBarItem(
            selected = tab == current,
            onClick = { onOpen(tab) },
            icon = { Icon(painterResource(tab.icon), null) },
            label = { Text(stringResource(tab.label)) }
        )
    }
}
