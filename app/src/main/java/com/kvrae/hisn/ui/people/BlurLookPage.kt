package com.kvrae.hisn.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.detection.BlurStrength
import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.ui.common.LockNote
import com.kvrae.hisn.ui.common.Option
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.ToggleRow

/** How strongly people are blurred, and how much around them. The example shows it at once. */
@Composable
fun BlurLookPage(settings: Settings, update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit) = Page(
    stringResource(R.string.blur_look), stringResource(R.string.blur_look_explanation), onBack = onBack
) {
    val locked = WaitingTime.isLocked(settings)
    val rule = settings.blurRule
    LockNote(locked)
    Row(
        Modifier.widthIn(max = 400.dp).fillMaxWidth().align(Alignment.CenterHorizontally),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
    ) {
        for (woman in listOf(true, false)) if (if (woman) rule.target.women else rule.target.men) {
            BlurExample(woman, rule, settings.blurStrength, Modifier.weight(1f, fill = false).widthIn(max = 200.dp))
        }
    }
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (strength in BlurStrength.entries) Option(
            stringResource(strength.label), stringResource(strength.text), strength == settings.blurStrength, !locked
        ) { update { it.copy(blurStrength = strength) } }
    }
    ToggleRow(
        stringResource(R.string.blur_wide), settings.blurWide, stringResource(R.string.blur_wide_text), !locked
    ) { on -> update { it.copy(blurWide = on) } }
    ToggleRow(
        stringResource(R.string.blur_whole), settings.blurWhole, stringResource(R.string.blur_whole_text), !locked
    ) { on -> update { it.copy(blurWhole = on) } }
    // Whoever blurs everyone already has them covered.
    if (rule.target != BlurTarget.EVERYONE) ToggleRow(
        stringResource(R.string.blur_small), settings.blurSmall, stringResource(R.string.blur_small_text), !locked
    ) { on -> update { it.copy(blurSmall = on) } }
}

val BlurStrength.label
    get() = when (this) {
        BlurStrength.LIGHT -> R.string.blur_light
        BlurStrength.MEDIUM -> R.string.blur_medium
        BlurStrength.STRONG -> R.string.blur_strong
        BlurStrength.FULL -> R.string.blur_full
    }

private val BlurStrength.text
    get() = when (this) {
        BlurStrength.LIGHT -> R.string.blur_light_text
        BlurStrength.MEDIUM -> R.string.blur_medium_text
        BlurStrength.STRONG -> R.string.blur_strong_text
        BlurStrength.FULL -> R.string.blur_full_text
    }
