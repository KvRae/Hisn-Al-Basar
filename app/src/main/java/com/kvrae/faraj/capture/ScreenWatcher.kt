package com.kvrae.faraj.capture

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.annotation.VisibleForTesting
import com.kvrae.faraj.R
import com.kvrae.faraj.blocking.PeopleBlur
import com.kvrae.faraj.data.detection.FrameFingerprint
import com.kvrae.faraj.data.detection.ScanEngine
import com.kvrae.faraj.data.detection.ScanLog
import com.kvrae.faraj.domain.detection.Outcome
import com.kvrae.faraj.domain.detection.Region
import com.kvrae.faraj.domain.detection.Strictness
import com.kvrae.faraj.domain.protection.ScrollTracker
import com.kvrae.faraj.domain.protection.StrikeTracker
import com.kvrae.faraj.domain.settings.Settings
import com.kvrae.faraj.domain.settings.SettingsRepository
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

/** Scans the screen whenever it changes, and applies one fixed rule: too high a score, close the app. */
class ScreenWatcher(
    private val service: AccessibilityService,
    private val repository: SettingsRepository,
) {
    private val apps = VisibleApps(service)
    private val closer = AppCloser(service, apps)
    private val blur = PeopleBlur(service)
    private val strikes = StrikeTracker()
    private val changes = Channel<Unit>(Channel.CONFLATED)
    private val scrolls = Channel<Unit>(Channel.CONFLATED)
    private var lastCapture = 0L
    private var restUntil = 0L

    /** The last frame that was allowed; only what changed since then is scanned. */
    private var lastSafe: SafeFrame? = null

    /** The app whose last frame looked unsafe, but not clearly enough to close it at once. */
    private var suspect: String? = null

    /** Call when something on the screen may have changed. */
    fun onScreenChanged() {
        changes.trySend(Unit)
    }

    /** Call when a page in [app] moves. */
    fun onScroll(app: String) {
        if (blur.onScroll(app)) scrolls.trySend(Unit)
    }

    /** Call when a window opens, moves or closes. */
    fun onWindowsChanged() = blur.onWindowsChanged()

    /** Watches until cancelled. Use on the main thread. */
    suspend fun watch() = coroutineScope {
        launch {
            // No event tells us that a page has stopped, so look again once it should have.
            scrolls.receiveAsFlow().collectLatest {
                delay(ScrollTracker.SETTLE_MS)
                onScreenChanged()
            }
        }
        watchChanges()
    }

    private suspend fun watchChanges() {
        try {
            while (!ScanEngine.load(service)) delay(RETRY_LOAD_MS)
            val power = service.getSystemService(PowerManager::class.java)
            while (true) {
                // Video often sends no events, so also scan on a timer.
                withTimeoutOrNull(IDLE_INTERVAL_MS) { changes.receive() }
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
        delay(IDLE_INTERVAL_MS)
    }

    private suspend fun check() {
        val settings = repository.settings.value
        val app = apps.toScan(settings.trustedApps)
        blur.clearUnlessFor(app)
        if (app == null) return
        if (strikes.isLocked(app, SystemClock.elapsedRealtime())) {
            return close(R.string.cover_locked, leavePageOf = null)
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
        if (changed != null || blur.isVeiled) updateBlur(frame, app, settings)
        if (changed == null && !simulateDetection) {
            frame.bitmap.recycle()
            return
        }
        val seen = before?.let(fingerprint::keepingUnchanged) ?: fingerprint
        scan(frame, SafeFrame(app, settings, seen), changed ?: whole)
    }

    /** Runs before the full scan, because it is much faster. */
    private suspend fun updateBlur(frame: Frame, app: String, settings: Settings) {
        if (!settings.blurPeople) blur.clear()
        else if (frame.showsOurBlur) blur.clearOnceStill(lastCapture)
        else blur.update(frame.bitmap, lastCapture, app, settings.blurTarget) { isShowing(app) }
    }

    private suspend fun scan(
        frame: Frame, candidate: SafeFrame, changed: Region
    ) {
        val (app, settings) = candidate
        lastSafe = null
        val result = ScanEngine.scan(
            frame.bitmap, settings.strictness, settings.thorough, changed
        ) ?: return
        frame.bitmap.recycle()
        val percent = (result.worst.explicit * 100).toInt() to (result.worst.sexy * 100).toInt()
        Log.d(TAG, "Scanned ${result.regionsScanned} areas in ${result.inferenceMs} ms: $percent")
        // A frame that contains our own patches says nothing about what is behind them.
        if (!result.blocked && !frame.showsOurBlur) lastSafe = candidate

        val unsure = result.blocked && !Strictness.isCertain(result.worst) && suspect != app
        suspect = if (unsure) app else null
        val rest = if (unsure) 0 else result.inferenceMs.coerceAtMost(MAX_REST_MS)
        restUntil = SystemClock.elapsedRealtime() + rest
        if (unsure && !simulateDetection) {
            ScanLog.add(app, Outcome.LOOKED_AGAIN)
            return onScreenChanged() // look again right away
        }

        // The user may have switched apps while the model was running.
        if (!result.blocked && !simulateDetection) return ScanLog.add(app, Outcome.CLEAR)
        if (!isShowing(app)) return
        ScanLog.add(app, Outcome.CLOSED)
        simulateDetection = false
        strikes.record(app, SystemClock.elapsedRealtime())
        close(R.string.cover_message, leavePageOf = app)
    }

    private suspend fun close(message: Int, leavePageOf: String?) =
        closer.close(service.applicationContext.getString(message), leavePageOf, onCovered = blur::clear)

    private fun isShowing(app: String) =
        apps.toScan(repository.settings.value.trustedApps) == app

    private suspend fun capture(settings: Settings): Frame? {
        val blurring = settings.blurPeople && PeopleBlur.isSupported
        if (blurring && PeopleBlur.isSupported) {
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
        private const val TAG = "FarajWatcher"
        /** Android rejects accessibility screenshots taken less than 333 ms apart. */
        private const val MIN_INTERVAL_MS = 350L

        /** The model uses the GPU that the open app draws with, so leave it as much time as we took. */
        private const val MAX_REST_MS = 350L
        private const val IDLE_INTERVAL_MS = 1_000L
        private const val RETRY_LOAD_MS = 15_000L

        /** Treats the next scan as a detection. Only the debug build's receiver sets this. */
        @Volatile
        @VisibleForTesting
        var simulateDetection = false
    }
}
