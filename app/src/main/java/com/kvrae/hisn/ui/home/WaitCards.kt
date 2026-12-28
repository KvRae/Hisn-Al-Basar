package com.kvrae.hisn.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.waiting.WaitingChange
import com.kvrae.hisn.ui.common.ArchIcon
import com.kvrae.hisn.ui.waiting.describe
import com.kvrae.hisn.ui.waiting.hours
import com.kvrae.hisn.ui.waiting.timeLeft

/** Something will become weaker, so the user should see it at once and can still change their mind. */
@Composable
fun WaitingCard(waiting: List<WaitingChange>, now: Long, onClick: () -> Unit) {
    val next = waiting.minByOrNull { it.readyAt } ?: return
    Surface(
        onClick, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                stringResource(R.string.waiting_card, next.describe()),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                stringResource(R.string.waiting_card_text, timeLeft(next.readyAt - now)),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun WaitCard(waitHours: Int, onClick: () -> Unit) = Surface(
    onClick, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor = MaterialTheme.colorScheme.onSurface
) {
    Row(
        Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArchIcon(R.drawable.ic_lock)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.wait), style = MaterialTheme.typography.titleSmall)
            Text(
                if (waitHours == 0) stringResource(R.string.wait_off)
                else stringResource(R.string.wait_is_on, hours(waitHours)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
