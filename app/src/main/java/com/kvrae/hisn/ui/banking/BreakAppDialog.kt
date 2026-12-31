package com.kvrae.hisn.ui.banking

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.data.apps.InstalledApp
import com.kvrae.hisn.data.apps.TrustedApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Which app the break is for. It is the only one that keeps its internet connection. */
@Composable
fun BreakAppDialog(onChosen: (String) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val apps by produceState<List<InstalledApp>?>(null) {
        value = withContext(Dispatchers.IO) { TrustedApps.candidates(context, forBreak = true) }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.break_choose)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.break_choose_text))
                if (apps == null) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                if (apps?.isEmpty() == true) Text(stringResource(R.string.break_choose_none))
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(apps.orEmpty(), key = { it.packageName }) { app ->
                        Box(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .clickable(role = Role.Button) { onChosen(app.packageName) },
                            contentAlignment = Alignment.CenterStart
                        ) { Text(app.label) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text(stringResource(R.string.close)) } }
    )
}
