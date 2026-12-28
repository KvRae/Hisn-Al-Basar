package com.kvrae.hisn.ui.home


import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.settings.Language
import com.kvrae.hisn.ui.common.Arch
import com.kvrae.hisn.ui.common.LanguageChoice
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep
import java.util.Date

/** Tells at a glance whether the user is protected, and offers the one thing that would fix it. */
@Composable
fun Hero(
    status: Status, breakUntil: Long,
    language: Language, onLanguage: (Language) -> Unit, onFix: () -> Unit,
) = CompositionLocalProvider(LocalContentColor provides Color.White) {
    // Not a Surface: that also cuts its content to the shape, for every frame while scrolling.
    Box(Modifier.fillMaxWidth().background(Deep, RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))) {
        LanguageChoice(
            language, onLanguage, Modifier.align(Alignment.TopEnd).padding(8.dp), color = OnDeep
        )
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 20.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Arch(status.open, Modifier.fillMaxWidth().height(172.dp).padding(bottom = 4.dp))
            Column(
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    stringResource(status.title), Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center
                )
                val end = DateFormat.getTimeFormat(LocalContext.current).format(Date(breakUntil))
                Text(
                    if (status == Status.ON_BREAK) stringResource(status.text, end)
                    else stringResource(status.text),
                    style = MaterialTheme.typography.bodyLarge,
                    color = OnDeep, textAlign = TextAlign.Center
                )
            }
            status.fix?.let {
                MainButton(stringResource(it), Modifier.padding(top = 8.dp), bright = true, onClick = onFix)
            }
        }
    }
}

private val Status.title
    get() = when (this) {
        Status.PROTECTED -> R.string.status_protected
        Status.STARTING -> R.string.status_starting
        Status.ON_BREAK -> R.string.break_title
        Status.SETUP_OPEN -> R.string.status_not_protected
        Status.MODEL_MISSING -> R.string.status_not_protected
        Status.OFF -> R.string.status_off
    }

private val Status.text
    get() = when (this) {
        Status.PROTECTED -> R.string.status_protected_text
        Status.STARTING -> R.string.model_loading
        Status.ON_BREAK -> R.string.break_notification
        Status.SETUP_OPEN -> R.string.setup_missing_required
        Status.MODEL_MISSING -> R.string.model_missing_body
        Status.OFF -> R.string.status_off_text
    }

private val Status.fix
    get() = when (this) {
        Status.PROTECTED, Status.STARTING -> null
        Status.ON_BREAK -> R.string.turn_back_on
        Status.SETUP_OPEN -> R.string.setup_finish
        Status.MODEL_MISSING -> R.string.update_play_services
        Status.OFF -> R.string.turn_on
    }
