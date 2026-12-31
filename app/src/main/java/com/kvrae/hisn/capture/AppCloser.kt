package com.kvrae.hisn.capture

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME
import android.util.Log
import com.kvrae.hisn.blocking.CoverOverlay
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Covers the screen and goes home. Android doesn't let us close another app, so we back out of the
 * page behind the cover. Reopening the app then doesn't show the same content.
 */
class AppCloser(private val service: AccessibilityService, private val apps: VisibleApps) {
    private val cover = CoverOverlay(service)

    /**
     * Suspends until the cover is gone, so it never ends up in a screenshot. After a detection, the
     * page in [leavePageOf] is left behind a reminder; an app that is still locked only gets a short prayer.
     */
    suspend fun close(leavePageOf: String?, onCovered: () -> Unit) {
        try {
            if (leavePageOf == null) {
                cover.showLocked()
                onCovered()
                delay(LOCKED_MS)
            } else {
                val read = CompletableDeferred<Unit>()
                val isShown = cover.showReminder { read.complete(Unit) }
                onCovered()
                backOutOf(leavePageOf)
                // Nobody may be there to tap, and the phone must not stay covered.
                if (isShown) withTimeoutOrNull(LONGEST_MS) { read.await() }
            }
            service.performGlobalAction(GLOBAL_ACTION_HOME)
            delay(HOME_ANIMATION_MS)
        } finally {
            cover.hide()
        }
    }

    private suspend fun backOutOf(app: String) {
        delay(BACK_INTERVAL_MS)
        var presses = 0
        while (presses < MAX_BACK_PRESSES && apps.active() == app) {
            service.performGlobalAction(GLOBAL_ACTION_BACK)
            presses++
            delay(BACK_INTERVAL_MS)
        }
        Log.i("HisnCloser", "Backed out with $presses presses")
    }

    private companion object {
        /** Enough to read the longest of the prayers. */
        const val LOCKED_MS = 7_000L
        const val LONGEST_MS = 60_000L
        const val BACK_INTERVAL_MS = 400L
        const val MAX_BACK_PRESSES = 6
        const val HOME_ANIMATION_MS = 600L
    }
}
