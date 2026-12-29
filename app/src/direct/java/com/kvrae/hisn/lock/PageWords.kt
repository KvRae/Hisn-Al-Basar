package com.kvrae.hisn.lock

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import com.kvrae.hisn.R
import com.kvrae.hisn.data.settings.inLanguage
import com.kvrae.hisn.domain.settings.Language
import com.kvrae.hisn.setup.wayToSwitch

/** The words to look for, as this phone writes them. What a phone doesn't tell is left out, never guessed. */
fun wordsOn(context: Context): Map<Sign, Set<String>> {
    val way = wayToSwitch(context)
    fun settings(name: String) = listOfNotNull(context.textOf("com.android.settings", name))
    return mapOf(
        Sign.NAME to ownNames(context),
        Sign.DEACTIVATE_ADMIN to settings("remove_device_admin"),
        Sign.UNINSTALL to settings("uninstall_text"),
        Sign.FORCE_STOP to settings("force_stop"),
        Sign.UNINSTALL_QUESTION to
            HisnPages.INSTALLERS.mapNotNull { context.textOf(it, "uninstall_application_text") },
        // Falls back to the name alone, which is also on other pages.
        Sign.SERVICE_SWITCH to listOfNotNull(way.switch.takeIf { it != way.app }),
        Sign.SERVICE_DESCRIPTION to
            listOf(context.inPhoneLanguage().getString(R.string.accessibility_description)),
    ).mapValues { (_, words) -> words.map(HisnPages::plain).filter { it.isNotEmpty() }.toSet() }
}

/** Another app may have the same name. Then a page with that name could be about either. */
fun isNameShared(context: Context): Boolean {
    val names = ownNames(context).map(HisnPages::plain)
    val manager = context.packageManager
    return manager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .filter { it.activityInfo.packageName != context.packageName }
        .any { HisnPages.plain(it.activityInfo.applicationInfo.loadLabel(manager)) in names }
}

/** Android writes the name in the phone's language, which may not be the one chosen in Hisn. */
private fun ownNames(context: Context) =
    Language.entries.map { context.inLanguage(it).getString(R.string.app_name) } +
        context.inPhoneLanguage().getString(R.string.app_name)

private fun Context.inPhoneLanguage() = createConfigurationContext(Resources.getSystem().configuration)

@SuppressLint("DiscouragedApi")
private fun Context.textOf(app: String, name: String): String? = try {
    val resources = createPackageContext(app, 0).inPhoneLanguage().resources
    // Google's installer keeps the names of the original.
    listOf(app, app.replace("com.google.android", "com.android"))
        .map { resources.getIdentifier(name, "string", it) }.firstOrNull { it != 0 }?.let(resources::getString)
} catch (_: PackageManager.NameNotFoundException) {
    null
}
