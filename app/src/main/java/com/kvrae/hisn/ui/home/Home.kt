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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.channel.strongLock
import com.kvrae.hisn.domain.protection.BreakPolicy
import com.kvrae.hisn.domain.settings.Language
import com.kvrae.hisn.domain.setup.SetupStep
import com.kvrae.hisn.domain.waiting.Choice
import com.kvrae.hisn.ui.Place
import com.kvrae.hisn.ui.common.ArchIcon
import com.kvrae.hisn.ui.common.OpensArrow
import com.kvrae.hisn.ui.common.TapCard
import com.kvrae.hisn.ui.common.Tiles
import com.kvrae.hisn.ui.common.arrives
import com.kvrae.hisn.ui.common.papered
import com.kvrae.hisn.ui.dashboard.DashboardState
import com.kvrae.hisn.ui.people.label
import com.kvrae.hisn.ui.strictness.label
import com.kvrae.hisn.ui.theme.Deep

/** Whether the user is protected, and the four things they can change, each on its own page. */
@Composable
fun Home(
    state: DashboardState, next: SetupStep?,
    onLanguage: (Language) -> Unit, onFix: (Status) -> Unit, onSetup: () -> Unit,
    onTurnOff: () -> Unit, onOpen: (Place) -> Unit, onMenu: () -> Unit,
) = Column(
    // The clock stays on the dark ground, also when the rest is scrolled.
    Modifier.fillMaxSize().background(Deep).statusBarsPadding()
        .background(MaterialTheme.colorScheme.background).papered(Tiles.SEBKA).verticalScroll(rememberScrollState())
) {
    val settings = state.settings
    val status = state.status(next)
    val left = BreakPolicy.left(settings.breakStarts, state.now)
    Hero(status, status.fix(strongLock.holds(settings)), settings.breakUntil, settings.language, onLanguage, onMenu) { onFix(status) }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WaitingCard(settings.waiting, state.now) { onOpen(Place.WAITING) }
        if (status == Status.PROTECTED && next != null) OpenStep(onSetup)
        CardRow(0) {
            Card(
                R.drawable.ic_strictness, stringResource(R.string.sexual_images),
                stringResource(R.string.closes_app, stringResource(settings.strictness.label)), Modifier.weight(1f),
                active = settings.enabled
            ) { onOpen(Place.STRICTNESS) }
            Card(
                R.drawable.ic_people, stringResource(R.string.people),
                if (!settings.blurPeople) stringResource(R.string.not_blurred)
                else stringResource(R.string.blurred, stringResource(settings.blurTarget.label)),
                Modifier.weight(1f), active = settings.enabled && settings.blurPeople
            ) { onOpen(Place.PEOPLE) }
        }
        CardRow(1) {
            Card(
                R.drawable.ic_sites, stringResource(R.string.adult_sites),
                stringResource(if (settings.readText == true) R.string.sites_on else R.string.sites_off),
                Modifier.weight(1f), active = settings.enabled && settings.readText == true
            ) { onOpen(Place.SITES) }
            Card(
                R.drawable.ic_banking, stringResource(R.string.banking),
                pluralStringResource(R.plurals.breaks_left, left, left), Modifier.weight(1f)
            ) { onOpen(Place.BANKING) }
        }
        WaitCard(settings.waitHours, Modifier.arrives(2)) { onOpen(Place.WAIT) }
        val asked = settings.waiting.any { it.choice == Choice.PROTECTION }
        if (settings.enabled && !asked) TurnOff(settings.waitHours, onTurnOff, { onOpen(Place.STOP) }, Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun CardRow(order: Int, cards: @Composable RowScope.() -> Unit) = Row(
    Modifier.arrives(order).fillMaxWidth().height(IntrinsicSize.Max),
    horizontalArrangement = Arrangement.spacedBy(12.dp), content = cards
)

/** [active]: this protects the user right now, which can be seen at a glance. */
@Composable
private fun Card(
    @DrawableRes icon: Int, title: String, now: String, modifier: Modifier, active: Boolean = false, onClick: () -> Unit,
) = TapCard(onClick, modifier.fillMaxHeight()) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            ArchIcon(icon)
            OpensArrow()
        }
        Text(title, style = MaterialTheme.typography.titleSmall)
        Now(now, active)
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
