package com.kvrae.hisn.ui.sites

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.ui.common.LockNote
import com.kvrae.hisn.ui.common.Note
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Point

/** What happens to inappropriate sites, and the sites the user adds. While protection is on, sites can only be added. */
@Composable
fun SitesPage(settings: Settings, update: ((Settings) -> Settings) -> Unit, onBack: () -> Unit) = Page(
    stringResource(R.string.sites_title), stringResource(R.string.sites_explanation), onBack = onBack
) {
    // Recognising sites is a part of reading words, which the user may have refused.
    if (settings.readText != true) Note(stringResource(R.string.sites_need_reading), problem = true)
    Point(stringResource(R.string.sites_private))
    Point(stringResource(R.string.sites_limits), good = false)
    Text(stringResource(R.string.own_sites), style = MaterialTheme.typography.titleMedium)
    val locked = WaitingTime.isLocked(settings)
    AddSite(settings.ownSites) { site -> update { it.copy(ownSites = it.ownSites + site) } }
    if (locked) LockNote(stringResource(R.string.own_sites_locked))
    settings.ownSites.sorted().forEach { site ->
        OwnSite(site, removable = !locked) { update { it.copy(ownSites = it.ownSites - site) } }
    }
}
