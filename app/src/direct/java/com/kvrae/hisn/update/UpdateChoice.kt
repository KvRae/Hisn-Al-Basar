package com.kvrae.hisn.update

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.common.LockNote
import com.kvrae.hisn.ui.common.ToggleRow

/** Looking is always possible. Whether Hisn does it by itself is a setting, so it is [locked] like all others. */
@Composable
fun UpdateChoice(updates: GithubUpdate, locked: Boolean) {
    val context = LocalContext.current
    val state by updates.state.collectAsStateWithLifecycle()
    var automatic by remember { mutableStateOf(updates.isAutomatic(context)) }
    ToggleRow(
        stringResource(R.string.update_automatic), automatic, stringResource(R.string.update_automatic_text), !locked
    ) {
        automatic = it
        updates.setAutomatic(context, it)
    }
    if (locked) LockNote(true)
    OutlinedButton({ updates.look(context) }, enabled = state != UpdateState.Looking) {
        Text(
            stringResource(
                when (state) {
                    UpdateState.Looking -> R.string.update_looking
                    UpdateState.UpToDate -> R.string.update_none
                    UpdateState.Unreachable -> R.string.update_unreachable
                    else -> R.string.update_look
                }
            )
        )
    }
}
