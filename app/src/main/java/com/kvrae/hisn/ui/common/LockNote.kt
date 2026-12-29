package com.kvrae.hisn.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R

/** Why the settings on a page can't be changed, or that they soon can't be. */
@Composable
fun LockNote(locked: Boolean) =
    Note(stringResource(if (locked) R.string.settings_locked else R.string.settings_will_lock), problem = true)
