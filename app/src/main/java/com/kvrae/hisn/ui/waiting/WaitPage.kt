package com.kvrae.hisn.ui.waiting

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.ui.common.LockNote
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.Note
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Point
import com.kvrae.hisn.ui.common.Tiles
import com.kvrae.hisn.ui.common.ToggleRow
import com.kvrae.hisn.ui.common.WallTiles
import com.kvrae.hisn.ui.common.tiled
import com.kvrae.hisn.ui.opening.WrittenText
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.Deep

/**
 * Lets the user decide in a calm moment how long a weak moment has to wait. Locked while protection is on, so
 * the setup shows it before protection starts, with a way to go on without it ([onSkip]).
 */
@Composable
fun WaitPage(
    settings: Settings, update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit,
    onSaved: () -> Unit = onBack, onSkip: (() -> Unit)? = null,
) = Page(
    stringResource(R.string.wait_title), stringResource(R.string.wait_explanation), onBack = onBack
) {
    WeaknessVerse()
    val on = settings.waitHours != 0
    val locked = WaitingTime.isLocked(settings)
    var planned by rememberSaveable { mutableIntStateOf(if (on) settings.waitHours else WaitingTime.SUGGESTED_HOURS) }
    var prayers by rememberSaveable { mutableStateOf(settings.prayersEndWait) }
    var asking by rememberSaveable { mutableStateOf(false) }
    if (on) Note(stringResource(R.string.wait_is_on, hours(settings.waitHours)))
    LockNote(locked)
    if (!locked || on) {
        Text(stringResource(R.string.wait_how_long), style = MaterialTheme.typography.titleSmall)
        Hours(planned, !locked) { planned = it }
    }
    Facts()
    ToggleRow(
        stringResource(R.string.prayers_title), prayers, stringResource(R.string.prayers_text), !locked
    ) { prayers = it }
    if (locked) return@Page
    MainButton(stringResource(if (on) R.string.wait_save else R.string.wait_start)) { asking = true }
    if (on) OutlinedButton({ update { it.copy(waitHours = 0) } }, Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.wait_stop))
    }
    if (onSkip != null) TextButton(onSkip, Modifier.fillMaxWidth()) { Text(stringResource(R.string.wait_skip)) }
    if (asking) Confirm(planned, prayers, { asking = false }) {
        asking = false
        update { it.copy(waitHours = planned, prayersEndWait = prayers) }
        onSaved()
    }
}

/** Why a waiting time helps: we were created weak, so it is better to decide in a calm moment. */
@Composable
private fun WeaknessVerse() = Surface(shape = MaterialTheme.shapes.large, color = Deep) {
    // Room above, or the signs over the first line would be cut off.
    Column(Modifier.fillMaxWidth().tiled(Tiles.ZELLIJ, WallTiles).padding(16.dp)) {
        WrittenText(stringResource(R.string.weakness_verse), { 1f }, Modifier.fillMaxWidth())
        Text(
            stringResource(R.string.weakness_verse_source), Modifier.fillMaxWidth(),
            color = Dawn, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center
        )
    }
}

/** What saving means, before it is too late to change it easily. */
@Composable
private fun Confirm(hours: Int, prayers: Boolean, onDismiss: () -> Unit, onSave: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.wait_save_question)) },
    text = {
        val wayOut = stringResource(if (prayers) R.string.wait_out_prayers else R.string.wait_out_istighfar)
        Text(stringResource(R.string.wait_save_text, hours(hours), wayOut))
    },
    confirmButton = { Button(onSave) { Text(stringResource(R.string.wait_save)) } },
    dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.back)) } }
)

/** Says openly what the wait can't do. */
@Composable
private fun Facts() {
    Point(stringResource(R.string.wait_weaker))
    Point(stringResource(R.string.wait_stronger))
    Point(stringResource(R.string.wait_limit), good = false)
}

@Composable
private fun Hours(chosen: Int, enabled: Boolean, onChoose: (Int) -> Unit) =
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        WaitingTime.HOURS.forEachIndexed { i, choice ->
            SegmentedButton(
                selected = choice == chosen,
                onClick = { onChoose(choice) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(i, WaitingTime.HOURS.size),
                icon = {},
                // The default sides are so wide that "12 hours" was cut off on narrow phones.
                contentPadding = PaddingValues(horizontal = 4.dp),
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
