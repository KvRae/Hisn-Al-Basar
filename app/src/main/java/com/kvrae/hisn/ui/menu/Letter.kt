package com.kvrae.hisn.ui.menu

import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R
import com.kvrae.hisn.ui.common.openInBrowser

/** What the user wants to write to us about. */
enum class Letter(val title: Int) { PROBLEM(R.string.menu_report), IDEA(R.string.menu_suggest) }

/** Says first that the page is public. Hisn adds nothing about the phone or the user, only the subject. */
@Composable
fun LetterDialog(letter: Letter, onClose: () -> Unit) {
    val context = LocalContext.current
    val subject = stringResource(letter.title)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(subject) },
        text = { Text(stringResource(R.string.write_text)) },
        confirmButton = {
            Button({
                onClose()
                context.openInBrowser(FEEDBACK_ADDRESS + Uri.encode("$subject: "))
            }) { Text(stringResource(R.string.write_open)) }
        },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.back)) } }
    )
}

private const val FEEDBACK_ADDRESS = "https://github.com/KvRae/hisn-al-basar-website/issues/new?title="
