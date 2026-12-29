package com.kvrae.hisn.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

@Composable
fun Tabs(current: Place, onOpen: (Place) -> Unit) = NavigationBar {
    Place.entries.filter { it.isTab }.forEach { tab ->
        NavigationBarItem(
            selected = tab == current,
            onClick = { onOpen(tab) },
            icon = { Icon(painterResource(tab.icon), null) },
            label = { Text(stringResource(tab.label)) }
        )
    }
}
