package com.kvrae.hisn.setup

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import androidx.core.text.BidiFormatter
import com.kvrae.hisn.R

/**
 * What to tap in Android's accessibility settings, in the words this phone uses. Only system apps may
 * open Hisn's own page there, so the user has to find it.
 */
data class WayToSwitch(
    /** The heading above the apps the user installed. */
    val heading: String,
    /** Xiaomi and Samsung hide those apps behind one more button. */
    val more: String?,
    /** Hisn, as Android writes it. */
    val app: String,
    /** The switch itself. */
    val switch: String,
)

fun wayToSwitch(context: Context): WayToSwitch {
    // Android's settings are in the phone's language, which may not be the one chosen in Hisn.
    val app = context.inPhoneLanguage().getString(R.string.app_name)
    val settings = context.phoneSettingsTexts()
    val more = when {
        isXiaomi -> settings?.text(XIAOMI_MORE_TITLE)
        isSamsung -> context.inPhoneLanguage().getString(R.string.way_installed)
        else -> null
    }
    val heading = settings?.text("user_installed_services_category_title").takeUnless { isSamsung }
    return WayToSwitch(
        heading = heading ?: more ?: context.getString(R.string.way_downloaded),
        more = more,
        app = app,
        switch = settings?.text("accessibility_service_primary_switch_title", app) ?: app,
    )
}

internal fun Context.inPhoneLanguage() = createConfigurationContext(Resources.getSystem().configuration)

internal fun Context.phoneSettingsTexts() = textsOf(SETTINGS)

internal fun Context.textsOf(app: String): Resources? = try {
    createPackageContext(app, 0).inPhoneLanguage().resources
} catch (_: PackageManager.NameNotFoundException) {
    null
}

/** What the accessibility settings are called here. Every brand puts them elsewhere, but their search finds them. */
fun nameOfAccessibility(context: Context): String =
    context.phoneSettingsTexts()?.text("accessibility_settings") ?: context.inPhoneLanguage().getString(R.string.way_accessibility)

/** What to tap on Hisn's info page after Android has refused the switch, in this phone's words. */
fun nameOfUnlocking(context: Context): String =
    context.phoneSettingsTexts()?.text("app_restricted_settings_lockscreen_title") ?: context.inPhoneLanguage().getString(R.string.unlock_entry)

/** For a name inside a sentence that may be written in the other direction. */
fun inSentence(name: String): String = BidiFormatter.getInstance().unicodeWrap(name)

/** The part of the page to scroll to and light up, on phones that can. */
internal fun Context.placeOfSwitch(service: String) =
    if (isXiaomi && wayToSwitch(this).more != null) "more_installed_services_preference" else service

/**
 * Android 13 and newer refuse this permission to apps that were installed from a file, until the user
 * allows it on the app's info page.
 */
fun isFromFile(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
    return context.packageManager.getInstallSourceInfo(context.packageName).packageSource in
        setOf(PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE, PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)
}

@SuppressLint("DiscouragedApi")
internal fun Resources.text(name: String, vararg values: Any, from: String = SETTINGS): String? {
    val id = getIdentifier(name, "string", from)
    return if (id == 0) null else getString(id, *values).takeIf { it.isNotBlank() }
}

val isSamsung get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

private const val SETTINGS = "com.android.settings"
private const val XIAOMI_MORE_TITLE = "more_installed_services_title"
