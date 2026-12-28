package com.kvrae.faraj.ui

import android.app.Activity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kvrae.faraj.ui.dashboard.Dashboard
import com.kvrae.faraj.ui.dashboard.DashboardViewModel
import com.kvrae.faraj.ui.disclosure.Disclosure

/** The dashboard, or the disclosure as long as the user hasn't agreed to it. */
@Composable
fun FarajScreen(viewModel: DashboardViewModel = viewModel()) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(Modifier.fillMaxSize()) { padding ->
        val modifier = Modifier.padding(padding).padding(horizontal = 20.dp)
        if (state.settings.consented) {
            Dashboard(state, viewModel, modifier)
        } else {
            Disclosure(
                language = state.settings.language,
                onLanguage = viewModel::setLanguage,
                onAccept = viewModel::acceptDisclosure,
                onDecline = { (context as? Activity)?.finish() },
                modifier = modifier,
            )
        }
    }
}
