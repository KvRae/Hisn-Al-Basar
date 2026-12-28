package com.kvrae.hisn.capture

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME
import android.os.SystemClock
import android.util.Log
import com.kvrae.hisn.blocking.CoverOverlay
import kotlinx.coroutines.delay

/**
 * Covers the screen and goes home. Android doesn't let us close another app, so we back out of the
 * page behind the cover. Reopening the app then doesn't show the same content.
 */
class AppCloser(private val service: AccessibilityService, private val apps: VisibleApps) {
    private val cover = CoverOverlay(service)

    /** Suspends until the cover is gone, so it never ends up in a screenshot. */
    suspend fun close(message: String, leavePageOf: String?, onCovered: () -> Unit) {
        try {
            // The verse needs time to be read. It belongs to what was just seen, not to a locked app.
            val verse = leavePageOf != null
            cover.show(message, verse)
            onCovered()
            val end = SystemClock.elapsedRealtime() + if (verse) VERSE_MS else COVER_MS
            if (leavePageOf != null) backOutOf(leavePageOf)
            delay(end - SystemClock.elapsedRealtime())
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
        const val COVER_MS = 3_000L
        const val VERSE_MS = 7_000L
        const val BACK_INTERVAL_MS = 400L
        const val MAX_BACK_PRESSES = 6
        const val HOME_ANIMATION_MS = 600L
    }
}
