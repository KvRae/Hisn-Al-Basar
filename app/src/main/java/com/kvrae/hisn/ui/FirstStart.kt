package com.kvrae.hisn.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.ui.dashboard.DashboardViewModel
import com.kvrae.hisn.ui.disclosure.Disclosure
import com.kvrae.hisn.ui.waiting.WaitPage
import com.kvrae.hisn.ui.welcome.Welcome

private enum class Step { WELCOME, DISCLOSURE, WAIT }

/** Everything before protection starts. Only the end of it counts as agreed: whoever leaves early starts again. */
@Composable
fun FirstStart(settings: Settings, viewModel: DashboardViewModel) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableStateOf(Step.WELCOME) }
    val back = { step = Step.entries[(step.ordinal - 1).coerceAtLeast(0)] }
    StatusBarIcons(onDark = step == Step.WELCOME)
    BackHandler(step != Step.WELCOME, back)
    AnimatedContent(step) { shown ->
        when (shown) {
            Step.WELCOME -> Welcome(settings.language, viewModel::setLanguage) { step = Step.DISCLOSURE }
            Step.DISCLOSURE -> Surface {
                Disclosure(
                    onAccept = { step = Step.WAIT },
                    onDecline = { (context as? Activity)?.finish() },
                    onBack = back,
                )
            }
            Step.WAIT -> Surface {
                Box(Modifier.navigationBarsPadding()) {
                    WaitPage(
                        settings, { viewModel.update(it) }, back,
                        onSaved = viewModel::acceptDisclosure, onSkip = viewModel::acceptDisclosure,
                    )
                }
            }
        }
    }
}
