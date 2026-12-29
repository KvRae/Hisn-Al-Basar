package com.kvrae.hisn.blocking

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.annotation.ChecksSdkIntAtLeast
import com.kvrae.hisn.data.detection.ScanEngine
import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.protection.ScrollTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Keeps the blurred patches in step with the app they were made for. While a page moves, they follow
 * it. Where that doesn't work, the whole app is softly blurred until it stops. Use on the main thread.
 */
class PeopleBlur(service: AccessibilityService) {
    private val overlay = if (isSupported) BlurOverlay(service) else null
    private val scrolling = ScrollTracker()
    private val page = PageFollower(service, ::moveAlong)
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

    /** The whole app is hidden, because it may show something sexual. */
    var isHidden = false
        private set

    /** Returns true if [app] needs a new look once it stops. */
    fun onScroll(app: String): Boolean {
        if (app != blurredApp) return false
        scrolling.onScroll(SystemClock.elapsedRealtime())
        if (isSupported && !page.follow(app) && hasPeople) veil()
        return true
    }

    private fun moveAlong() {
        if (isSupported) overlay?.moveTo(page.motion.now, page.motion.ahead(LATE_MS))
    }

    private fun veil() {
        if (isVeiled || isHidden) return
        if (isSupported) overlay?.veil()
        isVeiled = true
        Log.d(TAG, "Blurred everything")
    }

    fun onWindowsChanged() {
        if (isSupported) overlay?.onWindowsChanged()
    }

    /** Hides all of [app] behind a blurred copy of [frame] until the next [update] or [clear]. */
    suspend fun hideAll(frame: Bitmap, app: String) {
        if (!isSupported) return
        val whole = Region(0, 0, frame.width, frame.height)
        val cover = withContext(Dispatchers.Default) { BlurPatch.of(frame, whole, stays = true) }
        overlay?.cover(cover)
        blurredApp = app
        if (!isHidden) Log.d(TAG, "Hid everything")
        isHidden = true
    }

    /** Finds the [target] people in [frame] and covers them, if [app] is still showing by then. */
    suspend fun update(
        frame: Bitmap, capturedAt: Long, app: String, target: BlurTarget, isStillShowing: suspend () -> Boolean
    ) {
        if (isVeiled && isMoving(app, capturedAt) && !page.knowsTheWaySince(capturedAt)) return
        lastLook = capturedAt
        isHidden = false
        val start = SystemClock.elapsedRealtime()
        val people = ScanEngine.findPeople(frame, target) ?: return clear()
        val whole = Region(0, 0, frame.width, frame.height)
        val (patches, picture) = withContext(Dispatchers.Default) {
            people.map { BlurPatch.of(frame, it) } to BlurPatch.of(frame, whole, stays = true)
        }
        if (!isStillShowing()) return clear()
        val isMoving = isMoving(app, capturedAt)
        // The people have moved on since the capture, and nobody knows how far.
        if (isMoving && !page.knowsTheWaySince(capturedAt)) {
            if (people.isNotEmpty()) veil()
            return
        }
        if (isSupported) {
            overlay?.moveTo(page.motion.now, page.motion.ahead(LATE_MS))
            overlay?.show(patches, picture, page.motion.at(capturedAt))
        }
        if (!isMoving) people.firstOrNull().let {
            // Something next to a person moves the way that person does.
            page.prepare(app, it?.centreX ?: (frame.width / 2), it?.centreY ?: (frame.height / 2))
        }
        blurredApp = app
        hasPeople = people.isNotEmpty()
        isVeiled = false
        Log.d(TAG, "Blurred ${patches.size} areas in ${SystemClock.elapsedRealtime() - start} ms")
    }

    private fun isMoving(app: String, capturedAt: Long) =
        app == blurredApp && !scrolling.isStill(capturedAt)

    /** For when the app can't be captured without our blur, so [update] can't uncover it. */
    fun clearOnceStill(capturedAt: Long) {
        if ((isVeiled || isHidden) && scrolling.isStill(capturedAt)) clear()
    }

    /** Patches must not stay behind when another app opens. */
    fun clearUnlessFor(app: String?) {
        if (app != blurredApp) clear()
    }

    fun clear() {
        if (isSupported) overlay?.hide()
        page.stop()
        blurredApp = null
        hasPeople = false
        isVeiled = false
        isHidden = false
    }

    private val Region.centreX get() = (left + right) / 2
    private val Region.centreY get() = (top + bottom) / 2

    companion object {
        private const val TAG = "HisnBlur"

        /** Patches are drawn this long after the page, at most. */
        private const val LATE_MS = 60L

        @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        val isSupported get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    }
}
