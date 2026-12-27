package com.kvrae.faraj.ui

import android.app.Activity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.faraj.data.settings.SettingsStore
import com.kvrae.faraj.ui.dashboard.Dashboard
import com.kvrae.faraj.ui.disclosure.Disclosure

@Composable
fun FarajScreen() {
    val context = LocalContext.current
    val store = remember { SettingsStore.get(context) }
    val settings by store.settings.collectAsStateWithLifecycle()
    Scaffold(Modifier.fillMaxSize()) { padding ->
        val modifier = Modifier.padding(padding).padding(horizontal = 20.dp)
        if (settings.consented) {
            Dashboard(settings, store::update, modifier)
        } else {
            Disclosure(
                onAccept = { store.update { it.copy(consented = true, enabled = true) } },
                onDecline = { (context as? Activity)?.finish() },
                modifier = modifier,
            )
        }
    }
}
