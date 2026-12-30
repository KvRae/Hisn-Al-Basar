package com.kvrae.hisn.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.ui.common.battlements
import com.kvrae.hisn.ui.common.pops
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.Ink
import com.kvrae.hisn.ui.theme.OnDeep

/** The foot of the fortress: a dark wall with battlements. */
@Composable
fun Tabs(current: Place, onOpen: (Place) -> Unit) =
    NavigationBar(Modifier.battlements(Deep), containerColor = Deep) {
        val colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Ink, selectedTextColor = Dawn, indicatorColor = Dawn,
            unselectedIconColor = OnDeep, unselectedTextColor = OnDeep
        )
        Place.entries.filter { it.isTab }.forEach { tab ->
            NavigationBarItem(
                selected = tab == current,
                onClick = { onOpen(tab) },
                icon = { Icon(painterResource(tab.icon), null, Modifier.pops(tab == current)) },
                label = { Text(stringResource(tab.label)) },
                colors = colors
            )
        }
    }
