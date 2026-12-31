package com.kvrae.hisn.ui.common


import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.DeepLight
import com.kvrae.hisn.ui.theme.Ink

/** An icon in a small arch, the shape Hisn uses everywhere. */
@Composable
fun ArchIcon(@DrawableRes icon: Int, modifier: Modifier = Modifier) = Box(
    modifier.size(48.dp).background(
        DeepLight, LobedArch
    ),
    contentAlignment = Alignment.Center
) { Icon(painterResource(icon), null, Modifier.padding(top = 6.dp).size(22.dp), tint = Dawn) }

/** The one thing to do on a page. [bright] is for dark grounds. While it is [busy], it turns a ring and can't be tapped. */
@Composable
fun MainButton(
    text: String, modifier: Modifier = Modifier,
    enabled: Boolean = true, bright: Boolean = false, busy: Boolean = false, onClick: () -> Unit,
) = Button(
    onClick, modifier.fillMaxWidth().heightIn(min = 54.dp).semantics { if (busy) liveRegion = LiveRegionMode.Polite },
    enabled = enabled && !busy,
    shape = MaterialTheme.shapes.medium,
    colors = when {
        bright -> ButtonDefaults.buttonColors(Dawn, Ink)
        // Not grey: it is at work, not out of order.
        busy -> MaterialTheme.colorScheme.run {
            ButtonDefaults.buttonColors(disabledContainerColor = primary, disabledContentColor = onPrimary)
        }
        else -> ButtonDefaults.buttonColors()
    },
) {
    if (busy) {
        CircularProgressIndicator(Modifier.padding(end = 12.dp).size(18.dp), LocalContentColor.current, 2.dp)
    }
    Text(text, textAlign = TextAlign.Center)
}

/** A sentence that needs to be noticed. */
@Composable
fun Note(text: String, modifier: Modifier = Modifier, problem: Boolean = false) = Surface(
    modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.run { if (problem) errorContainer else surfaceVariant },
    contentColor = MaterialTheme.colorScheme.run { if (problem) onErrorContainer else onSurface },
) { Text(text, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium) }

/** What to expect ([good]) and what to watch out for. */
@Composable
fun Point(text: String, good: Boolean = true) =
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(
            painterResource(if (good) R.drawable.ic_check else R.drawable.ic_cross), null,
            Modifier.padding(top = 2.dp).size(20.dp),
            tint = MaterialTheme.colorScheme.run { if (good) primary else error }
        )
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }

/** Icon, name, explanation and what is currently the case. An arrow shows that a tap [opens] something. */
@Composable
fun InfoRow(
    @DrawableRes icon: Int, title: String, text: String, state: String, stateColor: Color,
    modifier: Modifier = Modifier, opens: Boolean = false,
) = Row(
    modifier.fillMaxWidth().padding(vertical = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    ArchIcon(icon)
    Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(state, style = MaterialTheme.typography.labelMedium, color = stateColor)
        if (opens) OpensArrow()
    }
}

/** On everything that leads to another page. */
@Composable
fun OpensArrow(modifier: Modifier = Modifier) = Icon(
    painterResource(R.drawable.ic_forward), null, modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant
)
