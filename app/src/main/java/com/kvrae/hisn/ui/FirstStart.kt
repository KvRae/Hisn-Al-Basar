package com.kvrae.hisn.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.kvrae.hisn.blocking.PeopleBlur
import com.kvrae.hisn.channel.strongLock
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.ui.common.LocalProgress
import com.kvrae.hisn.ui.common.Progress
import com.kvrae.hisn.ui.dashboard.DashboardViewModel
import com.kvrae.hisn.ui.disclosure.Disclosure
import com.kvrae.hisn.ui.people.PeoplePage
import com.kvrae.hisn.ui.strictness.StrictnessPage
import com.kvrae.hisn.ui.waiting.WaitPage
import com.kvrae.hisn.ui.welcome.Welcome

private enum class Step { WELCOME, DISCLOSURE, LEVEL, PEOPLE, WAIT, LOCK }

/** The pages on which something can be chosen. */
private val choices get() = steps.filter { it >= Step.LEVEL }

private val steps = Step.entries.filter {
    when (it) {
        Step.PEOPLE -> PeopleBlur.isSupported
        Step.LOCK -> strongLock.firstChoice != null
        else -> true
    }
}

/**
 * Everything before protection starts, with the choices that are locked from then on. Only the end of it counts as agreed: whoever leaves
 * early starts again.
 */
@Composable
fun FirstStart(settings: Settings, viewModel: DashboardViewModel) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableStateOf(Step.WELCOME) }
    val back = { step = steps[(steps.indexOf(step) - 1).coerceAtLeast(0)] }
    val next = {
        val following = steps.getOrNull(steps.indexOf(step) + 1)
        if (following == null) viewModel.acceptDisclosure() else step = following
    }
    val update = { change: (Settings) -> Settings -> viewModel.update(change); Unit }
    StatusBarIcons(onDark = step == Step.WELCOME)
    BackHandler(step != Step.WELCOME, back)
    AnimatedContent(step) { shown ->
        when (shown) {
            Step.WELCOME -> Welcome(settings.language, viewModel::setLanguage, next)
            Step.DISCLOSURE -> Surface {
                Disclosure(
                    onAccept = next,
                    onDecline = { (context as? Activity)?.finish() },
                    onBack = back,
                )
            }
            Step.LEVEL -> Choices(shown) { StrictnessPage(settings, update, back, next) }
            Step.PEOPLE -> Choices(shown) { PeoplePage(settings, update, back, onNext = next) }
            Step.WAIT -> Choices(shown) { WaitPage(settings, update, back, onSaved = next, onSkip = next) }
            Step.LOCK -> Choices(shown) { strongLock.firstChoice?.invoke(back, next) }
        }
    }
}

@Composable
private fun Choices(step: Step, page: @Composable () -> Unit) = Surface {
    CompositionLocalProvider(LocalProgress provides Progress(choices.indexOf(step) + 1, choices.size)) {
        Box(Modifier.navigationBarsPadding()) { page() }
    }
}
