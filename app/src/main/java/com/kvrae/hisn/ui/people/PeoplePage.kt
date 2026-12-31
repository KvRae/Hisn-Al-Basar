package com.kvrae.hisn.ui.people

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.blocking.PeopleBlur
import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.ui.common.InfoRow
import com.kvrae.hisn.ui.common.LockNote
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.Note
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Point
import com.kvrae.hisn.ui.common.TapCard
import com.kvrae.hisn.ui.common.ToggleRow
import com.kvrae.hisn.ui.common.TwoWays
import com.kvrae.hisn.ui.common.sinks

/**
 * Whether to blur people, and whom. The two pictures are the choice and show at once what it does. While protection is
 * on, the choice is only kept once the user adds it, because it can't be changed afterwards. [onLook] opens the page
 * about how the blur looks.
 */
@Composable
fun PeoplePage(settings: Settings, update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit, onLook: () -> Unit) {
    val adding = PeopleBlur.isSupported && WaitingTime.isLocked(settings) && !settings.blurPeople
    var draft by remember(adding) { mutableStateOf(settings) }
    if (!adding) People(settings, update, WaitingTime.isLocked(settings), onBack, onLook)
    else People(draft, { change -> draft = change(draft) }, locked = false, onBack, onLook = null) {
        MainButton(stringResource(R.string.layer_add), enabled = draft.blurPeople) {
            update { it.copy(blurPeople = true, blurTarget = draft.blurTarget) }
            onBack()
        }
    }
}

@Composable
private fun People(
    settings: Settings, update: ((Settings) -> Settings) -> Unit, locked: Boolean, onBack: () -> Unit,
    onLook: (() -> Unit)?, footer: (@Composable () -> Unit)? = null,
) =
    Page(stringResource(R.string.people_title), stringResource(R.string.people_explanation), onBack = onBack, footer = footer) {
        if (!PeopleBlur.isSupported) {
            Note(stringResource(R.string.blur_needs_android_11))
            return@Page
        }
        val on = settings.blurPeople
        LockNote(locked)
        val target = settings.blurTarget
        if (!locked) Text(stringResource(R.string.blur_tap), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val women = on && target.women
            val men = on && target.men
            fun choose(women: Boolean, men: Boolean) = BlurTarget.of(women, men).let { chosen ->
                update { it.copy(blurPeople = chosen != null, blurTarget = chosen ?: it.blurTarget) }
            }
            Choice(woman = true, women, !locked, Modifier.weight(1f)) { choose(it, men) }
            Choice(woman = false, men, !locked, Modifier.weight(1f)) { choose(women, it) }
        }
        ToggleRow(stringResource(R.string.blur_people), on, enabled = !locked) { wanted ->
            update { it.copy(blurPeople = wanted) }
        }
        if (on && onLook != null) TapCard(onLook, Modifier.fillMaxWidth()) {
            InfoRow(
                R.drawable.ic_eye, stringResource(R.string.blur_look), stringResource(R.string.blur_look_text),
                stringResource(settings.blurStrength.label), MaterialTheme.colorScheme.primary,
                Modifier.padding(horizontal = 16.dp), opens = true
            )
        }
        if (on && target != BlurTarget.EVERYONE) Note(stringResource(R.string.blur_unsure))
        TwoWays(blocking = false)
        Point(stringResource(R.string.blur_whole_body))
        Point(stringResource(R.string.blur_moving))
        Point(stringResource(R.string.blur_late), good = false)
        if (!PeopleBlur.seesBehind) Point(stringResource(R.string.blur_older_android), good = false)
    }

/** A picture that is blurred, or no longer, with a tap. */
@Composable
private fun Choice(woman: Boolean, blurred: Boolean, enabled: Boolean, modifier: Modifier, onChange: (Boolean) -> Unit) {
    val touches = remember { MutableInteractionSource() }
    Column(
        modifier.sinks(touches).clip(MaterialTheme.shapes.large)
            .toggleable(blurred, touches, LocalIndication.current, enabled, Role.Checkbox, onChange),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Portrait(woman, blurred)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
            Checkbox(blurred, onCheckedChange = null, enabled = enabled)
            Text(
                stringResource(if (woman) R.string.blur_women else R.string.blur_men),
                Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

val BlurTarget.label
    get() = when (this) {
        BlurTarget.WOMEN -> R.string.blur_women
        BlurTarget.MEN -> R.string.blur_men
        BlurTarget.EVERYONE -> R.string.blur_everyone
    }
