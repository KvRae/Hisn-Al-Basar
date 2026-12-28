package com.kvrae.faraj.blocking

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.annotation.ChecksSdkIntAtLeast
import com.kvrae.faraj.data.detection.ScanEngine
import com.kvrae.faraj.domain.detection.BlurTarget
import com.kvrae.faraj.domain.detection.Region
import com.kvrae.faraj.domain.protection.ScrollTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Keeps the blurred patches in step with the app they were made for. Patches can't follow a moving
 * page, so an app that shows people is blurred as a whole until it stops. Use on the main thread.
 */
class PeopleBlur(service: AccessibilityService) {
    private val overlay = if (isSupported) BlurOverlay(service) else null
    private val scrolling = ScrollTracker()
    private var blurredApp: String? = null
    private var hasPeople = false

    private var lastLook = 0L

    /** The user is waiting for a new look: everything is blurred, or a page has just stopped. */
    val isAwaited
        get() = isVeiled || blurredApp != null &&
            scrolling.hasStoppedSince(lastLook, SystemClock.elapsedRealtime())

    /** The whole app is blurred, and only a new look at a still page can end that. */
    var isVeiled = false
        private set

    /** Returns true if [app] needs a new look once it stops. */
    fun onScroll(app: String): Boolean {
        if (app != blurredApp) return false
        scrolling.onScroll(SystemClock.elapsedRealtime())
        if (hasPeople) veil()
        return true
    }

    private fun veil() {
        if (isVeiled) return
        if (isSupported) overlay?.veil()
        isVeiled = true
        Log.d(TAG, "Blurred everything")
    }

    fun onWindowsChanged() {
        if (isSupported) overlay?.onWindowsChanged()
    }

    /** Finds the [target] people in [frame] and covers them, if [app] is still showing by then. */
    suspend fun update(
        frame: Bitmap, capturedAt: Long, app: String, target: BlurTarget, isStillShowing: () -> Boolean
    ) {
        if (isVeiled && isMoving(app, capturedAt)) return
        lastLook = capturedAt
        val start = SystemClock.elapsedRealtime()
        val people = ScanEngine.findPeople(frame, target) ?: return clear()
        val whole = Region(0, 0, frame.width, frame.height)
        val (patches, page) = withContext(Dispatchers.Default) {
            people.map { BlurPatch.of(frame, it) } to BlurPatch.of(frame, whole)
        }
        if (!isStillShowing()) return clear()
        // The people have moved on since the capture, so patches would be in the wrong place.
        if (isMoving(app, capturedAt)) {
            if (people.isNotEmpty()) veil()
            return
        }
        if (isSupported) overlay?.show(patches, page)
        blurredApp = app
        hasPeople = people.isNotEmpty()
        isVeiled = false
        Log.d(TAG, "Blurred ${patches.size} areas in ${SystemClock.elapsedRealtime() - start} ms")
    }

    private fun isMoving(app: String, capturedAt: Long) =
        app == blurredApp && !scrolling.isStill(capturedAt)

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
        hasPeople = false
        isVeiled = false
    }

    companion object {
        private const val TAG = "FarajBlur"

        @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        val isSupported get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    }
}
