package com.kvrae.hisn.ui.permissions

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.settings.Language

/** Small, at the end of the page: for whoever wants to know more. */
@Composable
fun AboutLinks(language: Language, onLicences: () -> Unit) {
    val context = LocalContext.current
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Link(R.string.licences, onLicences)
        Link(R.string.privacy) { context.openPrivacyPolicy(language) }
    }
}

@Composable
private fun Link(label: Int, onClick: () -> Unit) = TextButton(onClick) {
    Text(
        stringResource(label), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** In the browser: Hisn itself loads no pages. */
private fun Context.openPrivacyPolicy(language: Language) {
    val address = when (language) {
        Language.ARABIC -> "https://kvrae.github.io/hisn-website/privacy/"
        Language.ENGLISH -> "https://kvrae.github.io/hisn-website/en/privacy/"
    }
    try {
        startActivity(Intent(Intent.ACTION_VIEW, address.toUri()))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, address, Toast.LENGTH_LONG).show()
    }
}
