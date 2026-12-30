package com.kvrae.hisn.blocking

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.annotation.ChecksSdkIntAtLeast
import com.kvrae.hisn.data.detection.FrameFingerprint
import com.kvrae.hisn.data.detection.PictureFinder
import com.kvrae.hisn.data.detection.ScanEngine
import com.kvrae.hisn.domain.detection.BlurRule
import com.kvrae.hisn.domain.detection.BlurStrength
import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.detection.covering
import com.kvrae.hisn.domain.protection.ScrollTracker
import com.kvrae.hisn.domain.protection.SteadyPeople
import com.kvrae.hisn.domain.protection.holds
import com.kvrae.hisn.domain.protection.Whereabouts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Keeps the blurred patches in step with the app they were made for. While a page moves, they follow
 * it. Where that doesn't work, the whole app is softly blurred until it stops. Use on the main thread.
 */
class PeopleBlur(service: AccessibilityService) {
    private val overlay = if (isSupported) BlurOverlay(service) else null
    private val scrolling = ScrollTracker()

    /** Without strips that scroll sideways. */
    private val pageScrolling = ScrollTracker()
    private val page = PageFollower(service, ::moveAlong)
    private val strip = RowFollower(service, ::moveAlong, ::onUnknownStrip)

    private val steady = SteadyPeople()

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

    /** The patches may be a little off, so they need a new look even if the page looks the same. */
    var isGuessed = false
        private set

    /** Someone who was covered wasn't found again, and only another look can tell whether they are gone. */
    val isUnsure get() = steady.isUnsure

    /** The whole app is hidden, because it may show something sexual. */
    var isHidden = false
        private set

    /** Returns true if [app] needs a new look once it stops. [strip] is set if only that scrolls, sideways. */
    fun onScroll(app: String, strip: StripScroll?): Boolean {
        if (app != blurredApp) return false
        val now = SystemClock.elapsedRealtime()
        scrolling.onScroll(now)
        if (strip == null) pageScrolling.onScroll(now)
        if (!isSupported) return true
        if (strip != null) this.strip.follow(page.motion.now, strip)
        else if (!page.follow(app) && hasPeople) veil()
        return true
    }

    private fun moveAlong() {
        if (!isSupported) return
        if (strip.isGuessed) isGuessed = true
        val now = Whereabouts(page.motion.now, strip.row, strip.along())
        overlay?.moveTo(now, now.copy(page = now.page + page.motion.ahead(LATE_MS), along = now.along + strip.ahead(LATE_MS)))
    }

    /** Nobody knows which strip moves. */
    private fun onUnknownStrip() {
        if (hasPeople && strip.row == null) veil()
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

    /** Finds the people in [frame] that [rule] includes and covers them, if [app] is still showing by then. */
    suspend fun update(
        frame: Bitmap, capturedAt: Long, app: String, rule: BlurRule, strength: BlurStrength,
        isStillShowing: suspend () -> Boolean
    ) {
        if (isVeiled && isPageMoving(app, capturedAt) && !page.knowsTheWaySince(capturedAt)) return
        lastLook = capturedAt
        if (isSupported) overlay?.veilGoal = strength.veilDp
        isHidden = false
        val start = SystemClock.elapsedRealtime()
        val found = ScanEngine.findPeople(frame, rule) ?: return clear()
        val fingerprint = withContext(Dispatchers.Default) { FrameFingerprint.of(frame) }
        val seen = whereabouts(capturedAt)
        val areas = withContext(Dispatchers.Default) {
            steady.after(
                found, seen, frame.width, frame.height,
                colourAt = { x, y -> fingerprint.colourAt(x, y, frame.width, frame.height) },
                cover = { areasFor(it, frame, rule, seen) }
            )
        }
        val whole = Region(0, 0, frame.width, frame.height)
        val (patches, picture) = withContext(Dispatchers.Default) {
            areas.map { BlurPatch.of(frame, it, strength) } to BlurPatch.of(frame, whole, stays = true)
        }
        if (!isStillShowing()) return clear()
        val isMoving = isMoving(app, capturedAt)
        // The people have moved on since the capture, and nobody knows how far.
        if (isPageMoving(app, capturedAt) && !page.knowsTheWaySince(capturedAt)) {
            if (areas.isNotEmpty()) veil()
            return
        }
        if (isSupported) {
            moveAlong()
            overlay?.show(patches, picture, whereabouts(capturedAt))
            isGuessed = isMoving && strip.isGuessed
        }
        if (!isMoving) areas.firstOrNull().let {
            // Something next to a person moves the way that person does.
            page.prepare(app, it?.centreX ?: (frame.width / 2), it?.centreY ?: (frame.height / 2))
        }
        blurredApp = app
        hasPeople = areas.isNotEmpty()
        isVeiled = false
        Log.d(TAG, "Blurred ${patches.size} areas in ${SystemClock.elapsedRealtime() - start} ms")
    }

    /** What to cover for [people]. Those in a strip that moves by itself are kept apart from the others. */
    private fun areasFor(people: List<Region>, frame: Bitmap, rule: BlurRule, at: Whereabouts): List<Region> {
        if (people.isEmpty()) return people
        val pictures = PictureFinder(frame)
        return people.groupBy { at.row?.holds(it, at.page) == true }.values.flatMap {
            covering(it, frame.width.toLong() * frame.height, rule.whole, pictures::around)
        }
    }

    /** Where everything was at [time]. */
    private fun whereabouts(time: Long) = Whereabouts(page.motion.at(time), strip.row, strip.alongAt(time))

    private fun isMoving(app: String, capturedAt: Long) =
        app == blurredApp && !scrolling.isStill(capturedAt)

    private fun isPageMoving(app: String, capturedAt: Long) =
        app == blurredApp && !pageScrolling.isStill(capturedAt)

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
        strip.stop()
        steady.forget()
        isGuessed = false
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
