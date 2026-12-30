package com.kvrae.hisn.ui.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.setup.Unlocking
import com.kvrae.hisn.setup.nameOfUnlocking
import com.kvrae.hisn.ui.common.Note

/** What to expect or to do, because Android refuses the switch to an app from a file at first. */
@Composable
fun UnlockHelp(unlocking: Unlocking) {
    val context = LocalContext.current
    when (unlocking) {
        Unlocking.EXPECT_REFUSAL -> Note(stringResource(R.string.unlock_expect))
        Unlocking.UNLOCK -> UnlockPicture(remember(context) { nameOfUnlocking(context) })
        Unlocking.TRY_AGAIN -> Note(stringResource(R.string.unlock_try_again))
    }
}

@Composable
private fun UnlockPicture(menuEntry: String) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Surface(
        Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Tap(1) {
                Icon(painterResource(R.drawable.ic_more), null)
                Name(stringResource(R.string.unlock_dots))
            }
            Tap(2) { Name(menuEntry) }
            Tap(3) { Name(stringResource(R.string.unlock_back)) }
        }
    }
    Note(stringResource(R.string.unlock_no_dots))
}
