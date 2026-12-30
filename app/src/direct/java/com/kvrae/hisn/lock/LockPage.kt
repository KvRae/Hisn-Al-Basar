package com.kvrae.hisn.lock

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.common.InfoRow
import com.kvrae.hisn.ui.common.LockNote
import com.kvrae.hisn.ui.common.MainButton
import com.kvrae.hisn.ui.common.Note
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Point
import com.kvrae.hisn.ui.common.ToggleRow
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep

/** On the Permissions page, because it is one more thing the user can allow. */
@Composable
fun LockEntry(on: Boolean) {
    val context = LocalContext.current
    InfoRow(
        R.drawable.ic_lock, stringResource(R.string.lock_title), stringResource(R.string.lock_entry),
        stringResource(if (on) R.string.on else R.string.off),
        MaterialTheme.colorScheme.run { if (on) primary else onSurfaceVariant },
        Modifier.clickable { context.startActivity(Intent(context, LockActivity::class.java)) }.padding(horizontal = 16.dp),
        opens = true
    )
}

/** Says what the lock does, what it doesn't, and the way out, all before the switch. */
@Composable
fun LockPage(on: Boolean, locked: Boolean, failed: Boolean, onChange: (Boolean) -> Unit, onBack: () -> Unit) =
    Page(stringResource(R.string.lock_title), stringResource(R.string.lock_explanation), onBack = onBack) {
        LockNote(locked)
        Facts()
        ToggleRow(
            stringResource(R.string.lock_switch), on, stringResource(R.string.lock_switch_text), !locked, onChange
        )
        if (failed) Note(stringResource(R.string.lock_failed), problem = true)
    }

/**
 * Before protection starts, because the lock can't be chosen afterwards. Going on without it is the main way.
 * [onTurnOn] leads to Android's question, and the setup only goes on once that was agreed to.
 */
@Composable
fun FirstLockPage(failed: Boolean, onTurnOn: () -> Unit, onSkip: () -> Unit, onBack: () -> Unit) =
    Page(stringResource(R.string.lock_title), stringResource(R.string.lock_first), onBack = onBack) {
        Facts()
        if (failed) Note(stringResource(R.string.lock_failed), problem = true)
        MainButton(stringResource(R.string.lock_skip), onClick = onSkip)
        OutlinedButton(onTurnOn, Modifier.fillMaxWidth()) { Text(stringResource(R.string.lock_first_on)) }
    }

/** All of it before the choice. */
@Composable
private fun Facts() {
    Point(stringResource(R.string.lock_uninstall))
    Point(stringResource(R.string.lock_pages))
    Point(stringResource(R.string.lock_rest))
    Point(stringResource(R.string.lock_reads))
    Point(stringResource(R.string.lock_no_rights))
    Point(stringResource(R.string.lock_limits), good = false)
    WayOut()
}

@Composable
private fun WayOut() = Surface(shape = MaterialTheme.shapes.large, color = Deep, contentColor = Color.White) {
    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.lock_out_title), style = MaterialTheme.typography.titleMedium)
        val ways = listOf(R.string.lock_out, R.string.lock_out_off, R.string.lock_out_again, R.string.lock_out_stopped)
        for (text in ways) {
            Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = OnDeep)
        }
    }
}
