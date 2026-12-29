package com.kvrae.hisn.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kvrae.hisn.capture.ScreenCaptureService
import com.kvrae.hisn.domain.detection.EngineState
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.setup.SetupStep
import com.kvrae.hisn.domain.setup.stepsFor
import com.kvrae.hisn.domain.waiting.Choice
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.setup.SetupScreens
import com.kvrae.hisn.setup.isXiaomi
import com.kvrae.hisn.setup.readPhoneSettings
import com.kvrae.hisn.ui.activity.ActivityPage
import com.kvrae.hisn.ui.activity.PhotoTest
import com.kvrae.hisn.ui.banking.BankingPage
import com.kvrae.hisn.ui.dashboard.DashboardState
import com.kvrae.hisn.ui.dashboard.DashboardViewModel
import com.kvrae.hisn.ui.home.Home
import com.kvrae.hisn.ui.home.Status
import com.kvrae.hisn.ui.opening.Dua
import com.kvrae.hisn.ui.opening.WrittenPage
import com.kvrae.hisn.ui.people.BlurLookPage
import com.kvrae.hisn.ui.people.PeoplePage
import com.kvrae.hisn.ui.permissions.PermissionsPage
import com.kvrae.hisn.ui.setup.SetupFlow
import com.kvrae.hisn.ui.sites.SitesOffPage
import com.kvrae.hisn.ui.sites.SitesPage
import com.kvrae.hisn.ui.sites.rememberSiteBlocking
import com.kvrae.hisn.ui.strictness.StrictnessPage
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.waiting.StopPage
import com.kvrae.hisn.ui.waiting.WaitPage
import com.kvrae.hisn.ui.waiting.WaitViewModel
import com.kvrae.hisn.ui.waiting.WaitingPage

/** Everything after consent: three tabs, and one page for each thing that can be changed. */
@Composable
fun MainScreens(state: DashboardState, viewModel: DashboardViewModel, start: Place, onLeave: () -> Unit) {
    val context = LocalContext.current
    val wait: WaitViewModel = viewModel()
    var place by rememberSaveable { mutableStateOf(start) }
    val update = { change: (Settings) -> Settings -> viewModel.update(change); Unit }
    val locked = WaitingTime.isLocked(state.settings)
    val sites = rememberSiteBlocking(
        locked = locked,
        waits = state.settings.waiting.any { it.choice == Choice.SITES },
        onTurnedOn = { place = Place.DUA },
    )
    val home = { place = Place.HOME }
    BackHandler(place != Place.HOME) { place = if (place == Place.BLUR_LOOK) Place.PEOPLE else Place.HOME }

    var phone by remember { mutableStateOf(readPhoneSettings(context)) }
    // Whenever the user comes back from Android's settings, and now and then while both are visible.
    LifecycleResumeEffect(state.now) {
        phone = readPhoneSettings(context)
        onPauseOrDispose {}
    }
    val steps = remember { stepsFor(ScreenCaptureService.isNeeded, isXiaomi) }
    val next = state.nextStep(steps, phone)
    // Android connects our service a moment after the app starts.
    val connecting = next == SetupStep.ACCESSIBILITY && phone.accessibility
    // Opens by itself right after consent and whenever protection can't work, then leads through the
    // optional steps too. Later on, a card on Home reminds of those.
    // Whoever asked for a page gets that page, not the setup.
    var showSetup by rememberSaveable {
        mutableStateOf(start == Place.HOME && state.settings.enabled && next?.required == true && !connecting)
    }
    val settingUp = showSetup && next != null && state.settings.enabled
    StatusBarIcons(onDark = place.isDark && !settingUp)
    if (settingUp && next != null) return SetupFlow(
        step = next,
        steps = steps,
        byWord = phone.needsWord(next),
        onConfirm = { viewModel.update { it.copy(confirmedSteps = it.confirmedSteps + next.name) } },
        onNotificationsChanged = { phone = readPhoneSettings(context) },
        onClose = { showSetup = false },
    )

    Scaffold(
        bottomBar = { if (place.isTab) Tabs(place) { place = it } },
        containerColor = if (place.isCalm) Deep else MaterialTheme.colorScheme.background,
        contentWindowInsets = if (place.isTab) WindowInsets() else ScaffoldInsets
    ) { padding: PaddingValues ->
        AnimatedContent(
            place, Modifier.padding(padding).consumeWindowInsets(padding),
            transitionSpec = { fadeIn() + slideInVertically { it / 24 } togetherWith fadeOut() }
        ) { shown ->
            Box {
                when (shown) {
                    Place.HOME -> Home(
                        state, if (connecting) null else next, sites.works, viewModel::setLanguage,
                        onFix = { status ->
                            when (status) {
                                Status.ON_BREAK -> SetupScreens.openAccessibility(context)
                                Status.MODEL_MISSING -> SetupScreens.openAppInfo(context)
                                else -> {
                                    viewModel.setProtection(true)
                                    showSetup = true
                                }
                            }
                        },
                        onSetup = { showSetup = true },
                        onTurnOff = { if (!viewModel.setProtection(false)) place = Place.WAITING },
                        onOpen = { place = it },
                    )
                    Place.ACTIVITY -> {
                        val scans by viewModel.scans.collectAsStateWithLifecycle()
                        val photo by viewModel.photo.collectAsStateWithLifecycle()
                        ActivityPage(scans) {
                            PhotoTest(photo, state.engine == EngineState.Ready, viewModel::testPhoto)
                        }
                    }
                    Place.PERMISSIONS ->
                        PermissionsPage(state, steps, phone, sites, onLeave) { place = Place.SITES }
                    Place.STRICTNESS -> StrictnessPage(state.settings, update, home)
                    Place.PEOPLE -> PeoplePage(state.settings, update, home, onLook = { place = Place.BLUR_LOOK })
                    Place.BLUR_LOOK -> BlurLookPage(state.settings, update) { place = Place.PEOPLE }
                    Place.SITES -> SitesPage(sites, locked, onTurnOff = { place = Place.SITES_OFF }, onBack = home)
                    Place.SITES_OFF -> SitesOffPage(
                        onTurnOff = {
                            place = Place.SITES
                            sites.turnOff()
                        },
                        onKeep = { place = Place.SITES },
                    )
                    Place.DUA -> {
                        val dua = rememberSaveable { Dua.entries.random() }
                        WrittenPage(dua.text, dua.source, afterSplash = false) { place = Place.SITES }
                    }
                    Place.BANKING -> {
                        val failed by viewModel.breakFailed.collectAsStateWithLifecycle()
                        BankingPage(state, failed, viewModel::startBreak, update, home)
                    }
                    Place.WAIT -> WaitPage(state.settings, update, home)
                    Place.STOP -> StopPage(
                        onStop = {
                            viewModel.setProtection(false)
                            home()
                        },
                        onKeep = home,
                    )
                    Place.WAITING -> {
                        val waiting = state.settings.waiting
                        // Settled, cancelled or allowed: Home shows what is the case now.
                        LaunchedEffect(waiting.isEmpty()) { if (waiting.isEmpty()) home() }
                        WaitingPage(
                            waiting, state.now, state.settings.prayersEndWait,
                            wait::cancelAll, wait::cancel, wait::allowNow, home
                        )
                    }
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
