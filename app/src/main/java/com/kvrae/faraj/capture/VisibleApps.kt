package com.kvrae.faraj.capture

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.accessibility.AccessibilityWindowInfo
import com.kvrae.faraj.domain.protection.appToScan

/** Knows which apps are on the screen. */
class VisibleApps(private val service: AccessibilityService) {
    private val neverScanned = findNeverScanned()

    /** The app that has the user's attention. */
    fun active(): String? = service.rootInActiveWindow?.packageName?.toString()

    /** The app a detection would be blamed on, or null if everything visible is skipped. */
    fun toScan(trusted: Set<String>): String? {
        val visible = service.windows
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && !it.isFloatingVideo() }
            .mapNotNull { it.root?.packageName?.toString() }
        return appToScan(active(), visible, neverScanned + trusted)
    }

    /** Going home doesn't close these, so blaming them would cover the screen again and again. */
    private fun AccessibilityWindowInfo.isFloatingVideo() =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isInPictureInPictureMode

    /** Home screens and system settings stay reachable, so protection can always be turned off. */
    private fun findNeverScanned(): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launchers = service.packageManager
            .queryIntentActivities(home, PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo.packageName }
        return launchers.toSet() + setOf(
            service.packageName, "com.android.systemui", "com.android.settings",
            // Shows Xiaomi's app lock. Closing it makes every locked app impossible to open.
            "com.miui.securitycenter",
        )
    }
}
