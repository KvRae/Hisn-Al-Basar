package com.kvrae.hisn.lock

/** Android's pages where Hisn can be uninstalled or switched off. */
enum class HisnPage { DEVICE_ADMIN, APP_INFO, UNINSTALL, ACCESSIBILITY }

/** What can be recognised on a page. A sign is there only if a text on the page is the same from start to end. */
enum class Sign {
    NAME, DEACTIVATE_ADMIN, UNINSTALL, FORCE_STOP, UNINSTALL_QUESTION, SERVICE_SWITCH, SERVICE_DESCRIPTION
}

/**
 * Works out whether a page is one of Android's pages about Hisn. When in doubt it isn't: holding back a page
 * that has nothing to do with Hisn would be worse than missing one that has.
 */
object HisnPages {
    private const val SETTINGS = "com.android.settings"

    /** Has the app info page on Xiaomi phones. */
    private const val XIAOMI_SECURITY = "com.miui.securitycenter"
    val INSTALLERS = setOf("com.android.packageinstaller", "com.google.android.packageinstaller")

    /** Pages of any other app are never looked at. */
    val APPS = INSTALLERS + SETTINGS + XIAOMI_SECURITY

    private val appInfo = setOf("InstalledAppDetails", "InstalledAppDetailsTop", "ApplicationsDetailsActivity")
    private val uninstall = setOf("UninstallerActivity", "UninstallLaunch")

    /** [activity] is the class of the open screen of this [app], if Android named it. */
    fun find(app: String, activity: String?, signs: Set<Sign>): HisnPage? {
        val screen = activity?.substringAfterLast('.')
        val named = Sign.NAME in signs
        return when (app) {
            in INSTALLERS ->
                HisnPage.UNINSTALL.takeIf { named && (screen in uninstall || Sign.UNINSTALL_QUESTION in signs) }
            SETTINGS -> when {
                named && (screen == "DeviceAdminAdd" || Sign.DEACTIVATE_ADMIN in signs) -> HisnPage.DEVICE_ADMIN
                named && isAppInfo(screen, signs) -> HisnPage.APP_INFO
                // Both are whole sentences about Hisn. Its name alone is also in the list of all services.
                Sign.SERVICE_SWITCH in signs || Sign.SERVICE_DESCRIPTION in signs -> HisnPage.ACCESSIBILITY
                else -> null
            }
            XIAOMI_SECURITY -> HisnPage.APP_INFO.takeIf { named && isAppInfo(screen, signs) }
            else -> null
        }
    }

    /** The page is often only one part of a screen that shows many, but no other has both buttons. */
    private fun isAppInfo(screen: String?, signs: Set<Sign>) =
        screen in appInfo || (Sign.UNINSTALL in signs && Sign.FORCE_STOP in signs)

    /** Which signs are among the [texts]. Stops reading as soon as they are enough. */
    fun find(app: String, activity: String?, texts: Sequence<CharSequence>, words: Map<Sign, Set<String>>): HisnPage? {
        val signs = mutableSetOf<Sign>()
        for (text in texts) {
            val plain = plain(text)
            val new = words.filterValues { plain in it }.keys
            if (signs.addAll(new)) find(app, activity, signs)?.let { return it }
        }
        return null
    }

    /** Without capitals, invisible marks for the writing direction, and differences in spacing. */
    fun plain(text: CharSequence) =
        text.replace(directionMarks, "").replace(spaces, " ").trim().lowercase()

    private val directionMarks = Regex("[\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]")
    private val spaces = Regex("[\\s\\u00A0]+")
}
