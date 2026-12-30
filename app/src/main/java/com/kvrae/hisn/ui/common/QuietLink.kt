package com.kvrae.hisn.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.net.toUri
import com.kvrae.hisn.R

/** For whoever wants to know more, without competing with what the page asks. */
@Composable
fun QuietLink(label: Int, onClick: () -> Unit) = TextButton(onClick) {
    Text(
        stringResource(label), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, textDecoration = TextDecoration.Underline
    )
}

/** Opens in the browser, in the language of the page: Hisn itself loads no pages. */
@Composable
fun PrivacyLink() {
    val context = LocalContext.current
    val address = stringResource(R.string.privacy_address)
    QuietLink(R.string.privacy) { context.openInBrowser(address) }
}

/** Hisn loads no pages itself. */
fun Context.openInBrowser(address: String) = try {
    startActivity(Intent(Intent.ACTION_VIEW, address.toUri()))
} catch (_: ActivityNotFoundException) {
    Toast.makeText(this, address, Toast.LENGTH_LONG).show()
}
