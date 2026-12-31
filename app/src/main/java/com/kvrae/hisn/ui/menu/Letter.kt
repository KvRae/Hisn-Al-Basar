package com.kvrae.hisn.ui.menu

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.BuildConfig
import com.kvrae.hisn.R

/** What the user wants to write to us about. */
enum class Letter(val title: Int, val template: Int) {
    PROBLEM(R.string.menu_report, R.string.letter_problem),
    IDEA(R.string.menu_suggest, R.string.letter_idea),
}

/**
 * Opens this letter in the user's email app when called. The user sees all of it, can change it, and sends it
 * themselves: Hisn sends nothing.
 */
@Composable
fun writer(letter: Letter): () -> Unit {
    val context = LocalContext.current
    val subject = "${stringResource(R.string.app_name)}: ${stringResource(letter.title)}"
    val phone = "${Build.MANUFACTURER} ${Build.MODEL}"
    val text = stringResource(letter.template, BuildConfig.VERSION_NAME, Build.VERSION.RELEASE, phone)
    val noApp = stringResource(R.string.letter_no_app, ADDRESS)
    return { context.write(subject, text, noApp) }
}

private fun Context.write(subject: String, text: String, noApp: String) = try {
    // As part of the address, because some email apps ignore the extras.
    val letter = Uri.parse("mailto:$ADDRESS?subject=${Uri.encode(subject)}&body=${Uri.encode(text)}")
    startActivity(Intent(Intent.ACTION_SENDTO, letter))
} catch (_: ActivityNotFoundException) {
    Toast.makeText(this, noApp, Toast.LENGTH_LONG).show()
}

private const val ADDRESS = "karamelmannai@gmail.com"
