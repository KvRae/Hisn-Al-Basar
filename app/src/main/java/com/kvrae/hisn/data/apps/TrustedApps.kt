package com.kvrae.hisn.data.apps

import com.kvrae.hisn.domain.waiting.WaitingTime
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build

data class InstalledApp(val packageName: String, val label: String)

/** Apps the user may exclude from scanning, meant for banking and payments. */
object TrustedApps {
    const val MAX = WaitingTime.MAX_TRUSTED_APPS

    private val NEVER_TRUSTED = setOf(
        "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.telegram.messenger.web",
        "org.thunderdog.challegram", "com.instagram.android", "com.instagram.barcelona",
        "com.facebook.katana", "com.facebook.lite", "com.facebook.orca", "com.twitter.android",
        "com.reddit.frontpage", "com.snapchat.android", "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill", "com.discord", "com.pinterest", "com.tumblr", "com.viber.voip",
        "com.imo.android.imoim", "org.thoughtcrime.securesms", "com.vkontakte.android",
        "com.google.android.youtube", "com.google.android.googlequicksearchbox",
        "com.google.android.apps.photos", "com.miui.gallery", "com.sec.android.gallery3d",
        "org.videolan.vlc", "com.android.vending",
    )

    /** Launchable apps, without browsers, social, photo, video, game and news apps. Slow. */
    fun candidates(context: Context): List<InstalledApp> {
        val packages = context.packageManager
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("http://example.com"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val flag = android.content.pm.PackageManager.MATCH_ALL
        val browsers = packages.queryIntentActivities(web, flag).map { it.activityInfo.packageName }
        val excluded = NEVER_TRUSTED + browsers + context.packageName
        val launchable = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packages.queryIntentActivities(launchable, 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName !in excluded && !it.showsMedia() }
            .map { InstalledApp(it.packageName, it.loadLabel(packages).toString()) }
            .sortedBy { it.label.lowercase() }
    }

    private fun ApplicationInfo.showsMedia(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && category in setOf(
            ApplicationInfo.CATEGORY_SOCIAL, ApplicationInfo.CATEGORY_IMAGE,
            ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_NEWS,
            ApplicationInfo.CATEGORY_GAME,
        )
}
