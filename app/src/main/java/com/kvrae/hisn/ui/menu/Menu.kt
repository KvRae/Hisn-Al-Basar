package com.kvrae.hisn.ui.menu

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.R
import com.kvrae.hisn.channel.SUPPORT_ADDRESS
import com.kvrae.hisn.ui.Place
import com.kvrae.hisn.ui.common.openInBrowser
import com.kvrae.hisn.ui.common.wall
import com.kvrae.hisn.ui.theme.Dawn
import com.kvrae.hisn.ui.theme.Deep
import com.kvrae.hisn.ui.theme.OnDeep

/** What isn't needed every day: writing to us, and what is behind Hisn. [onClose] comes with every choice. */
@Composable
fun Menu(onOpen: (Place) -> Unit, onClose: () -> Unit) = ModalDrawerSheet(
    drawerContainerColor = Deep, drawerContentColor = Color.White
) {
    val context = LocalContext.current
    val privacy = stringResource(R.string.privacy_address)
    var writing by rememberSaveable { mutableStateOf<Letter?>(null) }
    writing?.let { LetterDialog(it) { writing = null } }
    Column(Modifier.wall().fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp)) {
        Icon(painterResource(R.drawable.ic_hisn), null, Modifier.padding(start = 16.dp, top = 16.dp).size(48.dp), tint = Dawn)
        Text(
            stringResource(R.string.app_name),
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp).semantics { heading() },
            style = MaterialTheme.typography.headlineSmall
        )
        Item(R.drawable.ic_report, R.string.menu_report) { onClose(); writing = Letter.PROBLEM }
        Item(R.drawable.ic_idea, R.string.menu_suggest) { onClose(); writing = Letter.IDEA }
        SUPPORT_ADDRESS?.let { address ->
            Item(R.drawable.ic_heart, R.string.menu_support) { onClose(); context.openInBrowser(address) }
        }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = OnDeep.copy(alpha = .3f))
        Item(R.drawable.ic_about, R.string.menu_about) { onClose(); onOpen(Place.ABOUT) }
        Item(R.drawable.ic_permissions, R.string.privacy) { onClose(); context.openInBrowser(privacy) }
        Item(R.drawable.ic_page, R.string.licences) { onClose(); onOpen(Place.LICENCES) }
    }
}

@Composable
private fun Item(icon: Int, label: Int, onClick: () -> Unit) = NavigationDrawerItem(
    label = { Text(stringResource(label)) }, selected = false, onClick = onClick,
    icon = { Icon(painterResource(icon), null) },
    colors = NavigationDrawerItemDefaults.colors(
        unselectedContainerColor = Color.Transparent, unselectedIconColor = Dawn, unselectedTextColor = Color.White
    )
)
