package com.kvrae.hisn.ui.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.setup.inSentence
import com.kvrae.hisn.setup.wayToSwitch
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.Ink

/** What to tap in Android's settings, one after the other, looking the way it does there. */
@Composable
fun SettingsPicture() {
    val context = LocalContext.current
    val way = remember(context) { wayToSwitch(context) }
    var number = 0
    Surface(
        Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Small(stringResource(R.string.way_look_for, inSentence(way.heading)))
            if (way.more != null) Tap(++number) { Name(way.more) }
            Tap(++number) {
                HisnIcon()
                Name(way.app)
            }
            Tap(++number) {
                Name(way.switch)
                Switch(checked = true, onCheckedChange = null, Modifier.clearAndSetSemantics {})
            }
        }
    }
}

@Composable
internal fun Small(text: String) = Text(
    text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
internal fun RowScope.Name(text: String) =
    Text(text, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)

/** A row of Android's settings, with the [number] of the tap beside it. */
@Composable
internal fun Tap(number: Int, content: @Composable RowScope.() -> Unit) = Row(
    Modifier.semantics(mergeDescendants = true) {},
    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
) {
    Box(Modifier.size(28.dp).background(Dawn, CircleShape), contentAlignment = Alignment.Center) {
        Text("$number", color = Ink, style = MaterialTheme.typography.labelMedium)
    }
    Surface(
        Modifier.weight(1f), shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically, content = content
        )
    }
}

@Composable
internal fun HisnIcon() = Box(
    Modifier.size(38.dp).background(Deep, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center
) { Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(58.dp)) }
