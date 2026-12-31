package com.kvrae.hisn.capture

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.annotation.VisibleForTesting
import com.kvrae.hisn.blocking.PeopleBlur
import com.kvrae.hisn.blocking.StripScroll
import com.kvrae.hisn.data.detection.FrameFingerprint
import com.kvrae.hisn.data.detection.ScanEngine
import com.kvrae.hisn.data.detection.ScanLog
import com.kvrae.hisn.domain.detection.Outcome
import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.protection.LookPace
import com.kvrae.hisn.domain.protection.ScrollTracker
import com.kvrae.hisn.domain.protection.StrikeTracker
import com.kvrae.hisn.domain.protection.Suspicion
import com.kvrae.hisn.domain.protection.Verdict
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.settings.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Scans the screen whenever it changes, and applies one fixed rule: if both models find it sexual, close the app. */
class ScreenWatcher(
    private val service: AccessibilityService,
    private val repository: SettingsRepository,
    private val reader: ScreenReader,
) {
    private val apps = VisibleApps(service)
    private val closer = AppCloser(service, apps)
    private val blur = PeopleBlur(service)
    private val captureSwitch = CaptureSwitch(service, apps, repository)
    private val strikes = StrikeTracker()
    private val changes = Channel<Unit>(Channel.CONFLATED)
    private val scrolls = Channel<Unit>(Channel.CONFLATED)
    private val words = Channel<Unit>(Channel.CONFLATED)
    private var lastScroll = 0L
    private var lastCapture = 0L
    private var restUntil = 0L
    private var lastChange = 0L

    private val pace = LookPace()

    /** The last frame that was allowed; only what changed since then is scanned. */
    private var lastSafe: SafeFrame? = null

    private val suspicion = Suspicion()

    /** The app in which a page of a blocked site is open. */
    private var siteOpenIn: String? = null

    /** Call when something on the screen may have changed. */
    fun onScreenChanged() {
        lookAgain()
        words.trySend(Unit)
    }

    private fun lookAgain() {
        lastChange = SystemClock.elapsedRealtime()
        changes.trySend(Unit)
    }

    /** Call when a page in [app] moves, or only a [strip] in it, sideways. */
    fun onScroll(app: String, strip: StripScroll?) {
        lastScroll = SystemClock.elapsedRealtime()
        if (blur.onScroll(app, strip)) scrolls.trySend(Unit)
    }

    /** Call when a window opens, moves or closes. */
    fun onWindowsChanged() {
        blur.onWindowsChanged()
        captureSwitch.onWindowsChanged()
    }

    /** Call when an app shows another page, or another app comes to the front. */
    fun onPageOpened() {
        blur.onPageOpened()
        captureSwitch.onWindowsChanged()
    }

    /** Watches until cancelled. Use on the main thread. */
    suspend fun watch() = coroutineScope {
        launch {
            // No event tells us that a page has stopped, so look again once it should have.
            scrolls.receiveAsFlow().collectLatest {
                delay(ScrollTracker.SETTLE_MS)
                lookAgain()
            }
        }
        launch { watchWords() }
        launch { captureSwitch.run() }
        watchChanges()
    }

    /** Reads at most once a second, less often if the app is slow to answer, and never while a page moves. */
    private suspend fun watchWords() {
        for (change in words) {
            while (SystemClock.elapsedRealtime() - lastScroll < ScrollTracker.SETTLE_MS) delay(ScrollTracker.SETTLE_MS)
            val start = SystemClock.elapsedRealtime()
            val settings = repository.settings.value
            val app = if (settings.readText == true) apps.toScan(settings.trustedApps) else null
            if (app != null) {
                val reading = reader.read(app)
                val now = SystemClock.elapsedRealtime()
                if (reading.blockedSite) siteOpenIn = app
                if (isShowing(app) && suspicion.onRead(app, reading.hasLabel, now) || reading.blockedSite) lookAgain()
            }
            val took = SystemClock.elapsedRealtime() - start
            delay((took * READ_REST).coerceIn(READ_INTERVAL_MS, LONGEST_READ_INTERVAL_MS))
        }
    }

    private suspend fun watchChanges() {
        try {
            while (!ScanEngine.load(service)) delay(RETRY_LOAD_MS)
            val power = service.getSystemService(PowerManager::class.java)
            while (true) {
                // Video often sends no events, so also scan on a timer.
                if (withTimeoutOrNull(pace.waitMs) { changes.receive() } != null) pace.onReported()
                if (power.isInteractive) checkSafely()
            }
        } finally {
            blur.clear()
        }
    }

    private suspend fun checkSafely() = try {
        check()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Scan failed", e)
        delay(LookPace.IDLE_MS)
    }

    private suspend fun check() {
        pace.onStart()
        val settings = repository.settings.value
        val app = apps.toScan(settings.trustedApps)
        captureSwitch.follow(app)
        blur.clearUnlessFor(app)
        suspicion.forgetUnlessFor(app)
        if (app != siteOpenIn) siteOpenIn = null
        if (app == null) return
        if (siteOpenIn == app) {
            siteOpenIn = null
            ScanLog.add(app, Outcome.CLOSED)
            return close(leavePageOf = app)
        }
        if (strikes.isLocked(app, SystemClock.elapsedRealtime())) {
            return close(leavePageOf = null)
        }

        val earliest = maxOf(lastCapture + MIN_INTERVAL_MS, if (blur.isAwaited) 0 else restUntil)
        delay(earliest - SystemClock.elapsedRealtime())
        lastCapture = SystemClock.elapsedRealtime()
        val frame = capture(settings) ?: return
        val fingerprint = fingerprintOf(frame.bitmap)
        // Areas that were allowed before and still look the same don't need another scan.
        val before = lastSafe?.takeIf { it.app == app && it.settings == settings }?.fingerprint
        val whole = Region(0, 0, frame.bitmap.width, frame.bitmap.height)
        val changed =
            if (before == null) whole
            else fingerprint.changedArea(before, frame.bitmap.width, frame.bitmap.height)
        if (changed != null && blur.isOutdatedBy(changed, app, frame.bitmap.width, frame.bitmap.height)) {
            frame.bitmap.recycle()
            return lookAgain()
        }
        if (changed == null) suspicion.sawNothingNew()
        val mustHide = suspicion.mustHide(lastCapture)
        // Behind our cover nothing can be judged, so try again.
        if (mustHide && frame.showsOurBlur) return frame.bitmap.recycle()
        // Closing the app matters more than keeping the blur up to date.
        if (mustHide && changed != null && !blur.isHidden) blur.hideAll(frame.bitmap, app)
        val scanFirst = suspicion.isUrgent && changed != null
        val needsLook = blur.isVeiled || blur.isHidden || blur.isGuessed || blur.isUnsure
        if (!scanFirst && !mustHide && (changed != null || needsLook)) updateBlur(frame, app, settings)
        pace.onLooked(hasChanged = changed != null)
        if (changed == null && !simulateDetection) {
            frame.bitmap.recycle()
            if (mustHide) lookAgain()
            return
        }
        val seen = before?.let(fingerprint::keepingUnchanged) ?: fingerprint
        var pauses = 0
        val isClosed = scan(frame, SafeFrame(app, settings, seen), changed ?: whole) {
            if (!scanFirst && !mustHide && pauses < MAX_PAUSES && blurNewPeople(app, settings)) pauses++
        }
        if (!isClosed && isShowing(app)) {
            if (suspicion.mustHide(SystemClock.elapsedRealtime())) blur.hideAll(frame.bitmap, app)
            else if (scanFirst) updateBlur(frame, app, settings)
        }
        frame.bitmap.recycle()
    }

    /** Usually runs before the full scan, because it is much faster. */
    private suspend fun updateBlur(frame: Frame, app: String, settings: Settings) {
        if (!settings.blurPeople) blur.clear()
        else if (frame.showsOurBlur) blur.clearOnceStill(lastCapture)
        else {
            blur.update(frame.bitmap, lastCapture, app, settings.blurRule, settings.blurStrength) { isShowing(app) }
            // Nothing may change any more, so don't wait for that.
            if (blur.isUnsure) lookAgain()
        }
    }

    /** Blurs who has come onto the screen since the last capture, while a scan pauses. False if nothing was done. */
    private suspend fun blurNewPeople(app: String, settings: Settings): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (!settings.blurPeople || !PeopleBlur.isSupported || blur.isHidden) return false
        if (lastChange <= lastCapture || now - lastCapture < MIN_INTERVAL_MS || !isShowing(app)) return false
        lastCapture = SystemClock.elapsedRealtime()
        val frame = capture(settings) ?: return true
        updateBlur(frame, app, settings)
        frame.bitmap.recycle()
        return true
    }

    /** Returns true if the app had to be closed. */
    private suspend fun scan(
        frame: Frame, candidate: SafeFrame, changed: Region, pause: suspend () -> Unit
    ): Boolean {
        val (app, settings) = candidate
        lastSafe = null
        val result = ScanEngine.scan(
            frame.bitmap, settings.strictness, settings.thorough, changed, pause
        ) ?: return false
        val percent = (result.worst.explicit * 100).toInt() to (result.worst.sexy * 100).toInt()
        val opinion = (result.opinion * 100).toInt()
        Log.d(TAG, "Scanned ${result.regionsScanned} areas in ${result.inferenceMs} ms: $percent, then $opinion")
        // A frame that contains our own patches says nothing about what is behind them.
        if (!result.blocked && !frame.showsOurBlur) lastSafe = candidate

        val now = SystemClock.elapsedRealtime()
        val verdict =
            if (simulateDetection) Verdict.CLOSE
            else suspicion.judge(app, result.opinion, settings.strictness, now)
        val rest = if (verdict == Verdict.LOOK_AGAIN) 0 else result.inferenceMs.coerceAtMost(if (settings.blurPeople) SHORT_REST_MS else MAX_REST_MS)
        restUntil = now + rest
        if (verdict != Verdict.CLOSE) {
            ScanLog.add(app, if (result.blocked) Outcome.LOOKED_AGAIN else Outcome.CLEAR)
            // Videos seldom report a change, so don't wait for one.
            if (verdict == Verdict.LOOK_AGAIN) lookAgain()
            return false
        }

        // The user may have switched apps while the model was running.
        if (!isShowing(app)) return false
        ScanLog.add(app, Outcome.CLOSED)
        simulateDetection = false
        strikes.record(app, now)
        close(leavePageOf = app)
        return true
    }

    private suspend fun close(leavePageOf: String?) = closer.close(leavePageOf, onCovered = blur::clear)

    private suspend fun isShowing(app: String) =
        apps.toScan(repository.settings.value.trustedApps) == app

    private suspend fun capture(settings: Settings): Frame? {
        val blurring = (settings.blurPeople || blur.isHidden) && PeopleBlur.isSupported
        if (blurring && !PeopleBlur.seesBehind) {
            val isSuspicious = suspicion.mustHide(SystemClock.elapsedRealtime())
            return blur.behind(isSuspicious) { ScreenshotTaker(service).screen() }?.let { (screen, showsOurBlur) -> Frame(screen, showsOurBlur) }
        }
        if (blurring && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ScreenshotTaker(service).screenWithoutOverlays()?.let { return Frame(it, false) }
        }
        val screen =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ScreenshotTaker(service).screen()
            else withContext(Dispatchers.Default) { ScreenCaptureService.running.value?.takeFrame() }
        return screen?.let { Frame(it, showsOurBlur = blurring) }
    }

    private suspend fun fingerprintOf(bitmap: Bitmap) =
        withContext(Dispatchers.Default) { FrameFingerprint.of(bitmap) }

    private class Frame(val bitmap: Bitmap, val showsOurBlur: Boolean)

    private data class SafeFrame(
        val app: String,
        val settings: Settings,
        val fingerprint: FrameFingerprint,
    )

    companion object {
        private const val TAG = "HisnWatcher"
        /** Android rejects accessibility screenshots taken less than 333 ms apart. */
        private const val MIN_INTERVAL_MS = 350L

        /** The open app needs the phone too, so leave it as much time as we took. */
        private const val MAX_REST_MS = 350L

        /** New people wait to be blurred. */
        private const val SHORT_REST_MS = 80L

        /** How often a scan may wait for the blur. More would let it close the app too late. */
        private const val MAX_PAUSES = 2
        private const val READ_INTERVAL_MS = 1_000L
        private const val LONGEST_READ_INTERVAL_MS = 3_000L

        /** Rest so many times as long as reading took. */
        private const val READ_REST = 15
        private const val RETRY_LOAD_MS = 15_000L

        /** Treats the next scan as a detection. Only the debug build's receiver sets this. */
        @Volatile
        @VisibleForTesting
        var simulateDetection = false
    }
}
