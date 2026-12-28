package com.kvrae.hisn.ui.waiting

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.Note
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Point
import com.kvrae.hisn.ui.common.ToggleRow

/** Lets the user decide in a calm moment how long a weak moment has to wait. */
@Composable
fun WaitPage(settings: Settings, update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit) = Page(
    stringResource(R.string.wait_title), stringResource(R.string.wait_explanation), onBack = onBack
) {
    val on = settings.waitHours != 0
    var planned by rememberSaveable { mutableIntStateOf(WaitingTime.SUGGESTED_HOURS) }
    if (on) Note(stringResource(R.string.wait_is_on, hours(settings.waitHours)))
    Text(stringResource(R.string.wait_how_long), style = MaterialTheme.typography.titleSmall)
    Hours(if (on) settings.waitHours else planned) { chosen ->
        if (on) update { it.copy(waitHours = chosen) } else planned = chosen
    }
    Facts()
    ToggleRow(
        stringResource(R.string.prayers_title), settings.prayersEndWait, stringResource(R.string.prayers_text)
    ) { allowed -> update { it.copy(prayersEndWait = allowed) } }
    if (on) OutlinedButton({ update { it.copy(waitHours = 0) } }, Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.wait_stop))
    } else MainButton(stringResource(R.string.wait_start)) { update { it.copy(waitHours = planned) } }
}

/** Says openly what the wait can't do. */
@Composable
private fun Facts() {
    Point(stringResource(R.string.wait_weaker))
    Point(stringResource(R.string.wait_stronger))
    Point(stringResource(R.string.wait_limit), good = false)
}

@Composable
private fun Hours(chosen: Int, onChoose: (Int) -> Unit) =
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        WaitingTime.HOURS.forEachIndexed { i, choice ->
            SegmentedButton(
                selected = choice == chosen,
                onClick = { onChoose(choice) },
                shape = SegmentedButtonDefaults.itemShape(i, WaitingTime.HOURS.size),
                icon = {},
                label = {
                    Text(
                        hours(choice), style = MaterialTheme.typography.labelMedium,
                        softWrap = false, maxLines = 1
                    )
                }
            )
        }
    }

/** Whole days read better than 24 or 72 hours. */
@Composable
fun hours(hours: Int): String =
    if (hours >= 24) pluralStringResource(R.plurals.days, hours / 24, hours / 24)
    else pluralStringResource(R.plurals.hours, hours, hours)
