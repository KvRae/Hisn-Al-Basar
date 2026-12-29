package com.kvrae.hisn.ui.home


import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.protection.BreakPolicy
import com.kvrae.hisn.domain.settings.Language
import com.kvrae.hisn.domain.setup.SetupStep
import com.kvrae.hisn.domain.waiting.Choice
import com.kvrae.hisn.ui.Place
import com.kvrae.hisn.ui.common.ArchIcon
import com.kvrae.hisn.ui.dashboard.DashboardState
import com.kvrae.hisn.ui.people.label
import com.kvrae.hisn.ui.strictness.label
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.waiting.hours

/** Whether the user is protected, and the four things they can change, each on its own page. */
@Composable
fun Home(
    state: DashboardState, next: SetupStep?, sitesBlocked: Boolean,
    onLanguage: (Language) -> Unit, onFix: (Status) -> Unit, onSetup: () -> Unit,
    onTurnOff: () -> Unit, onOpen: (Place) -> Unit,
) = Column(
    // The clock stays on the dark ground, also when the rest is scrolled.
    Modifier.fillMaxSize().background(Deep).statusBarsPadding()
        .background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())
) {
    val settings = state.settings
    val status = state.status(next)
    val left = BreakPolicy.left(settings.breakStarts, state.now)
    Hero(status, settings.breakUntil, settings.language, onLanguage) { onFix(status) }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WaitingCard(settings.waiting, state.now) { onOpen(Place.WAITING) }
        if (status == Status.PROTECTED && next != null) OpenStep(onSetup)
        CardRow {
            Card(
                R.drawable.ic_strictness, stringResource(R.string.sexual_images),
                stringResource(R.string.closes_app, stringResource(settings.strictness.label)), Modifier.weight(1f)
            ) { onOpen(Place.STRICTNESS) }
            Card(
                R.drawable.ic_people, stringResource(R.string.people),
                if (!settings.blurPeople) stringResource(R.string.not_blurred)
                else stringResource(R.string.blurred, stringResource(settings.blurTarget.label)),
                Modifier.weight(1f)
            ) { onOpen(Place.PEOPLE) }
        }
        CardRow {
            Card(
                R.drawable.ic_sites, stringResource(R.string.adult_sites),
                stringResource(if (sitesBlocked) R.string.sites_on else R.string.sites_off),
                Modifier.weight(1f)
            ) { onOpen(Place.SITES) }
            Card(
                R.drawable.ic_banking, stringResource(R.string.banking),
                pluralStringResource(R.plurals.breaks_left, left, left), Modifier.weight(1f)
            ) { onOpen(Place.BANKING) }
        }
        WaitCard(settings.waitHours) { onOpen(Place.WAIT) }
        val asked = settings.waiting.any { it.choice == Choice.PROTECTION }
        if (settings.enabled && !asked) TurnOff(settings.waitHours, onTurnOff, { onOpen(Place.STOP) }, Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun CardRow(cards: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().height(IntrinsicSize.Max),
    horizontalArrangement = Arrangement.spacedBy(12.dp), content = cards
)

@Composable
private fun Card(
    @DrawableRes icon: Int, title: String, now: String, modifier: Modifier, onClick: () -> Unit,
) = Surface(
    onClick, modifier.fillMaxHeight(),
    shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor = MaterialTheme.colorScheme.onSurface
) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ArchIcon(icon, Modifier.padding(bottom = 6.dp))
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(
            now,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Protection works, but may stop without the user noticing. */
@Composable
private fun OpenStep(onSetup: () -> Unit) = Surface(
    shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.errorContainer
) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 2.dp)) {
        Text(
            stringResource(R.string.setup_missing_optional),
            style = MaterialTheme.typography.bodyMedium
        )
        TextButton(onSetup, Modifier.offset(x = (-12).dp)) {
            Text(stringResource(R.string.setup_finish))
        }
    }
}

@Composable
private fun TurnOff(
    waitHours: Int, onTurnOff: () -> Unit, onStopPage: () -> Unit, modifier: Modifier,
) {
    var asking by rememberSaveable { mutableStateOf(false) }
    TextButton({ if (waitHours == 0) onStopPage() else asking = true }, modifier) {
        Text(stringResource(R.string.turn_off), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (asking) AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text(stringResource(R.string.turn_off_question)) },
        text = { Text(stringResource(R.string.turn_off_wait, hours(waitHours))) },
        confirmButton = { Button({ asking = false }) { Text(stringResource(R.string.stay_protected)) } },
        dismissButton = {
            TextButton({ asking = false; onTurnOff() }) { Text(stringResource(R.string.turn_off)) }
        }
    )
}
