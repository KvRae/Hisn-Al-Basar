package com.kvrae.faraj.blocking

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.annotation.ChecksSdkIntAtLeast
import com.kvrae.faraj.data.detection.ScanEngine
import com.kvrae.faraj.domain.detection.Region
import com.kvrae.faraj.domain.protection.ScrollTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Keeps the blurred patches in step with the app they were made for. Patches can't follow a moving
 * page, so the whole app is blurred until it stops. Use on the main thread.
 */
class PeopleBlur(service: AccessibilityService) {
    private val overlay = if (isSupported) BlurOverlay(service) else null
    private val scrolling = ScrollTracker()
    private var blurredApp: String? = null

    /** The whole app is blurred, and only a new look at a still page can end that. */
    var isVeiled = false
        private set

    /** Returns true if [app] is now blurred because it moves. */
    fun onScroll(app: String): Boolean {
        if (app != blurredApp) return false
        scrolling.onScroll(SystemClock.elapsedRealtime())
        if (!isVeiled) {
            if (isSupported) overlay?.veil()
            Log.d(TAG, "Blurred everything")
        }
        isVeiled = true
        return true
    }

    fun onWindowsChanged() {
        if (isSupported) overlay?.onWindowsChanged()
    }

    /** Finds people in [frame] and covers them, if [app] is still showing by then. */
    suspend fun update(frame: Bitmap, capturedAt: Long, app: String, isStillShowing: () -> Boolean) {
        if (app == blurredApp && !scrolling.isStill(capturedAt)) return
        val start = SystemClock.elapsedRealtime()
        val people = ScanEngine.findPeople(frame) ?: return clear()
        val whole = Region(0, 0, frame.width, frame.height)
        val (patches, page) = withContext(Dispatchers.Default) {
            people.map { BlurPatch.of(frame, it) } to BlurPatch.of(frame, whole)
        }
        if (!isStillShowing()) return clear()
        // The page may have started to move while we looked for people.
        if (app == blurredApp && !scrolling.isStill(capturedAt)) return
        if (isSupported) overlay?.show(patches, page)
        blurredApp = app
        isVeiled = false
        Log.d(TAG, "Blurred ${patches.size} areas in ${SystemClock.elapsedRealtime() - start} ms")
    }

    /** For when the app can't be captured without our blur, so [update] can't end the veil. */
    fun clearOnceStill(capturedAt: Long) {
        if (isVeiled && scrolling.isStill(capturedAt)) clear()
    }

    /** Patches must not stay behind when another app opens. */
    fun clearUnlessFor(app: String?) {
        if (app != blurredApp) clear()
    }

    fun clear() {
        if (isSupported) overlay?.hide()
        blurredApp = null
        isVeiled = false
    }

    companion object {
        private const val TAG = "FarajBlur"

        @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        val isSupported get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    }
}
