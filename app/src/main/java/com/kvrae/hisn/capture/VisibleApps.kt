package com.kvrae.hisn.capture

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityWindowInfo
import com.kvrae.hisn.domain.protection.appToScan
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/** Knows which apps are on the screen. */
class VisibleApps(private val service: AccessibilityService) {
    private val neverScanned = findNeverScanned()

    /** The app that has the user's attention. */
    suspend fun active(): String? = withContext(dispatcher) { activeNow() }

    /** The app a detection would be blamed on, or null if everything visible is skipped. */
    suspend fun toScan(trusted: Set<String>): String? = withContext(dispatcher) {
        val start = SystemClock.elapsedRealtime()
        val visible = service.windows
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && !it.isFloatingVideo() }
            .mapNotNull { it.top()?.packageName?.toString() }
        val app = appToScan(activeNow(), visible, neverScanned + trusted)
        val took = SystemClock.elapsedRealtime() - start
        if (took >= SLOW_MS) Log.d("HisnApps", "Waited $took ms for the open app")
        app
    }

    // Android would otherwise fetch more of the page ahead.
    private fun activeNow() =
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) service.getRootInActiveWindow(0)
        else service.rootInActiveWindow)?.packageName?.toString()

    private fun AccessibilityWindowInfo.top() =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) getRoot(0) else root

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

    private companion object {
        const val SLOW_MS = 16L

        // Asking waits for the other app, which must not hold up our blur.
        val dispatcher by lazy {
            Executors.newSingleThreadExecutor { Thread(it, "hisn-apps") }.asCoroutineDispatcher()
        }
    }
}
