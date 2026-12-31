package com.kvrae.hisn.ui.menu

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.hisn.BuildConfig
import com.kvrae.hisn.R
import com.kvrae.hisn.channel.DOWNLOAD_ADDRESS
import com.kvrae.hisn.ui.common.Arch
import com.kvrae.hisn.ui.common.Page
import com.kvrae.hisn.ui.common.Point
import com.kvrae.hisn.ui.common.openInBrowser

/** What Hisn is for, who makes it, and what it can't do. */
@Composable
fun AboutPage(onBack: () -> Unit) = Page(
    stringResource(R.string.menu_about), stringResource(R.string.about_explanation), onBack = onBack
) {
    Arch(1f, Modifier.fillMaxWidth().height(172.dp))
    Text(stringResource(R.string.about_maker), style = MaterialTheme.typography.titleSmall)
    Point(stringResource(R.string.about_private))
    Point(stringResource(R.string.about_free))
    Point(stringResource(R.string.about_limits), good = false)
    Text(
        stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    // Hisn has no internet permission, so the browser looks for new versions.
    DOWNLOAD_ADDRESS?.let { address ->
        val context = LocalContext.current
        OutlinedButton({ context.openInBrowser(address) }) { Text(stringResource(R.string.about_new_version)) }
    }
}
