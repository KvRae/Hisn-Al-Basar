package com.kvrae.hisn.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.blocking.PeopleBlur
import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.ui.common.LockNote
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.Note
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Point
import com.kvrae.hisn.ui.common.ToggleRow

/**
 * Whether to blur people, and whom. The two pictures show at once what a choice does. The setup shows it
 * too, and goes on with [onNext].
 */
@Composable
fun PeoplePage(
    settings: Settings, update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit, onNext: (() -> Unit)? = null,
) =
    Page(
        stringResource(R.string.people_title), stringResource(R.string.people_explanation),
        onBack = onBack
    ) {
        if (!PeopleBlur.isSupported) {
            Note(stringResource(R.string.blur_needs_android_14))
            return@Page
        }
        val locked = WaitingTime.isLocked(settings)
        val on = settings.blurPeople
        LockNote(locked)
        val target = settings.blurTarget
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Portrait(woman = true, blurred = on && target != BlurTarget.MEN, Modifier.weight(1f))
            Portrait(woman = false, blurred = on && target != BlurTarget.WOMEN, Modifier.weight(1f))
        }
        ToggleRow(stringResource(R.string.blur_people), on, enabled = !locked) { wanted ->
            update { it.copy(blurPeople = wanted) }
        }
        if (on) {
            Text(stringResource(R.string.whose_pictures), style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                BlurTarget.entries.forEachIndexed { i, choice ->
                    SegmentedButton(
                        selected = choice == target,
                        onClick = { update { it.copy(blurTarget = choice) } },
                        enabled = !locked,
                        shape = SegmentedButtonDefaults.itemShape(i, BlurTarget.entries.size),
                        label = { Text(stringResource(choice.label)) }
                    )
                }
            }
            if (target != BlurTarget.EVERYONE) Note(stringResource(R.string.blur_unsure))
        }
        Point(stringResource(R.string.blur_whole_body))
        Point(stringResource(R.string.blur_moving))
        Point(stringResource(R.string.blur_late), good = false)
        if (onNext != null) MainButton(stringResource(R.string.next), onClick = onNext)
    }

val BlurTarget.label
    get() = when (this) {
        BlurTarget.WOMEN -> R.string.blur_women
        BlurTarget.MEN -> R.string.blur_men
        BlurTarget.EVERYONE -> R.string.blur_everyone
    }
