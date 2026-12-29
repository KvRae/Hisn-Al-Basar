package com.kvrae.hisn.ui.setup

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R
import com.kvrae.hisn.setup.SetupScreens
import com.kvrae.hisn.ui.common.Note

/** For whoever comes back without success, because Android refused the switch to an app from a file. */
@Composable
fun RestrictedHelp() = Column {
    val context = LocalContext.current
    Note(stringResource(R.string.restricted_help))
    OutlinedButton({ SetupScreens.openAppInfo(context) }) { Text(stringResource(R.string.app_info)) }
}
