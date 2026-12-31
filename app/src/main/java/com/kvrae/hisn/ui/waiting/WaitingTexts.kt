package com.kvrae.hisn.ui.waiting

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.detection.Strictness
import com.kvrae.hisn.domain.waiting.Choice
import com.kvrae.hisn.domain.waiting.WaitingChange
import com.kvrae.hisn.ui.people.label
import com.kvrae.hisn.ui.strictness.label
import java.text.SimpleDateFormat
import java.util.Date

/** What will happen, in the words of the page where it was chosen. */
@Composable
fun WaitingChange.describe(): String = when (choice) {
    Choice.PROTECTION -> stringResource(R.string.turn_off)
    Choice.STRICTNESS -> Strictness.entries.find { it.name == value }?.let {
        stringResource(R.string.waiting_value, stringResource(R.string.sexual_images), stringResource(it.label))
    }.orEmpty()
    Choice.THOROUGH -> stringResource(R.string.waiting_off, stringResource(R.string.thorough))
    Choice.TEXT -> stringResource(R.string.waiting_off, stringResource(R.string.read_text))
    Choice.BLUR -> BlurTarget.entries.find { it.name == value }
        ?.let { stringResource(R.string.blurred, stringResource(it.label)) }
        ?: stringResource(R.string.waiting_off, stringResource(R.string.blur_people))
    Choice.TRUSTED_APP -> stringResource(R.string.waiting_trust, appName(value))
    Choice.SITES -> stringResource(R.string.sites_turn_off)
    Choice.PRAYERS -> stringResource(R.string.prayers_title)
    Choice.WAIT -> when (val hours = value.toIntOrNull() ?: 0) {
        0 -> stringResource(R.string.wait_stop)
        else -> stringResource(R.string.waiting_value, stringResource(R.string.wait), hours(hours))
    }
}

/** For example "Tuesday 17:30", in the language of the app. */
@Composable
fun WaitingChange.moment(): String {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = if (DateFormat.is24HourFormat(LocalContext.current)) "EEEEHmm" else "EEEEhmma"
    return SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, pattern), locale).format(Date(readyAt))
}

@Composable
fun timeLeft(ms: Long): String {
    // Never says 0 while something still waits.
    val minutes = ((ms + 30_000) / 60_000).coerceAtLeast(1).toInt()
    return stringResource(R.string.time_left, minutes / 60, minutes % 60)
}

@Composable
private fun appName(packageName: String): String {
    val packages = LocalContext.current.packageManager
    return remember(packageName) {
        runCatching { packages.getApplicationLabel(packages.getApplicationInfo(packageName, 0)).toString() }
            .getOrDefault(packageName)
    }
}
