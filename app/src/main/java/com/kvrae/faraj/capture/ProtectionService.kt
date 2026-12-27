package com.kvrae.faraj.capture

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.VisibleForTesting
import com.kvrae.faraj.MainActivity
import com.kvrae.faraj.R
import com.kvrae.faraj.blocking.BlurOverlay
import com.kvrae.faraj.blocking.BlurPatch
import com.kvrae.faraj.blocking.CoverOverlay
import com.kvrae.faraj.data.detection.FrameFingerprint
import com.kvrae.faraj.data.detection.ScanEngine
import com.kvrae.faraj.data.detection.ScanLog
import com.kvrae.faraj.data.settings.SettingsStore
import com.kvrae.faraj.domain.protection.StrikeTracker
import com.kvrae.faraj.domain.protection.appToScan
import com.kvrae.faraj.domain.settings.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Watches the screen and applies one fixed rule: score above the threshold -> cover, then go home.
 * Nothing is scanned until the user has consented and switched protection on.
 */
class ProtectionService : AccessibilityService() {
    private var scope: CoroutineScope? = null
    private var overlay: CoverOverlay? = null
    private var blur: BlurOverlay? = null
    private var blurredApp: String? = null
    private val strikes = StrikeTracker()
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private var ignoredApps = emptySet<String>()
    private var lastCapture = 0L

    /** The last frame that was fully scanned and allowed; frames that look the same are skipped. */
    private var lastSafe: SafeFrame? = null

    private class SafeFrame(
        val app: String,
        val settings: Settings,
        val fingerprint: FrameFingerprint,
    )

    override fun onServiceConnected() {
        stop()
        overlay = CoverOverlay(this)
        if (canBlur) blur = BlurOverlay(this)
        ignoredApps = findIgnoredApps()
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = newScope
        _connected.value = true
        instance = this
        SettingsStore.get(this).update { it.copy(everStarted = true, breakUntil = 0) }
        if (returnToAppWhenEnabled) {
            returnToAppWhenEnabled = false
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        }
        newScope.launch {
            SettingsStore.get(this@ProtectionService).settings
                .map { it.active }
                .distinctUntilChanged()
                .collectLatest { active ->
                    if (active) try {
                        watch()
                    } finally {
                        clearBlur()
                    }
                }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        wake.trySend(Unit)
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        stop()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        stop()
        super.onDestroy()
    }

    private fun stop() {
        scope?.cancel()
        scope = null
        overlay?.hide()
        overlay = null
        clearBlur()
        blur = null
        _connected.value = false
        if (instance === this) instance = null
    }

    private suspend fun watch() {
        while (!ScanEngine.load(this)) delay(RETRY_LOAD_MS)
        val power = getSystemService(PowerManager::class.java)
        while (true) {
            // Video often sends no events, so also scan on a timer.
            withTimeoutOrNull(IDLE_INTERVAL_MS) { wake.receive() }
            if (!power.isInteractive) continue
            try {
                check()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scan failed", e)
                delay(IDLE_INTERVAL_MS)
            }
        }
    }

    private suspend fun check() {
        val app = appOnScreen()
        if (app != blurredApp) clearBlur()
        if (app == null) return
        if (strikes.isLocked(app, SystemClock.elapsedRealtime())) {
            coverAndClose(getString(R.string.cover_locked), leavePageOf = null)
            return
        }

        delay(lastCapture + MIN_INTERVAL_MS - SystemClock.elapsedRealtime())
        val start = SystemClock.elapsedRealtime()
        lastCapture = start
        val settings = SettingsStore.get(this).settings.value
        val blurring = settings.blurPeople && canBlur
        val cleanFrame =
            if (blurring && canBlur) ScreenshotTaker(this).screenWithoutOverlays() else null
        val frame = cleanFrame ?: capture() ?: return
        val captureMs = SystemClock.elapsedRealtime() - start

        val fingerprint = withContext(Dispatchers.Default) { FrameFingerprint.of(frame) }
        val safe = lastSafe
        if (!simulateDetection && safe != null && safe.app == app && safe.settings == settings &&
            safe.fingerprint.looksLike(fingerprint)
        ) {
            frame.recycle()
            return
        }
        lastSafe = null
        // Faces first: this is much faster than the full scan.
        if (!blurring) clearBlur()
        else if (cleanFrame != null) blurPeople(cleanFrame, app)
        val result = ScanEngine.scan(frame, settings.strictness, settings.thorough) ?: return
        frame.recycle()
        Log.d(TAG, "Scanned ${result.regionsScanned} areas in ${result.inferenceMs} ms")
        // A frame that contains our own patches says nothing about what is behind them.
        if (!result.blocked && (!blurring || cleanFrame != null)) lastSafe = SafeFrame(app, settings, fingerprint)
        ScanLog.add(app, captureMs, result)

        // The user may have switched apps while the model was running.
        val blocked = result.blocked || simulateDetection
        if (!blocked || appOnScreen() != app) return
        simulateDetection = false
        strikes.record(app, SystemClock.elapsedRealtime())
        coverAndClose(getString(R.string.cover_message), leavePageOf = app)
    }

    private suspend fun blurPeople(frame: Bitmap, app: String) {
        val start = SystemClock.elapsedRealtime()
        val people = ScanEngine.findPeople(frame) ?: return
        val patches = withContext(Dispatchers.Default) { people.map { BlurPatch.of(frame, it) } }
        if (appOnScreen() != app) return clearBlur()
        if (canBlur) blur?.show(patches)
        blurredApp = app
        Log.d(TAG, "Blurred ${patches.size} areas in ${SystemClock.elapsedRealtime() - start} ms")
    }

    private fun clearBlur() {
        if (canBlur) blur?.hide()
        blurredApp = null
    }

    /**
     * Scanning is paused meanwhile, so the cover never ends up in a screenshot.
     * Android doesn't let us close another app, so we back out of the page in [leavePageOf]
     * behind the cover. Reopening the app then doesn't show the same content.
     */
    private suspend fun coverAndClose(message: String, leavePageOf: String?) {
        val cover = overlay ?: return
        try {
            cover.show(message)
            clearBlur()
            val end = SystemClock.elapsedRealtime() + COVER_MS
            if (leavePageOf != null) {
                delay(BACK_INTERVAL_MS)
                var presses = 0
                while (presses < MAX_BACK_PRESSES && foregroundApp() == leavePageOf) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    presses++
                    delay(BACK_INTERVAL_MS)
                }
                Log.i(TAG, "Backed out with $presses presses")
            }
            delay(end - SystemClock.elapsedRealtime())
            performGlobalAction(GLOBAL_ACTION_HOME)
            delay(HOME_ANIMATION_MS)
        } finally {
            cover.hide()
        }
    }

    /** The app a detection would be blamed on, or null if everything visible is skipped. */
    private fun appOnScreen(): String? {
        val active = foregroundApp()
        val visible = windows
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && !it.isFloatingVideo() }
            .mapNotNull { it.root?.packageName?.toString() }
        val trusted = SettingsStore.get(this).settings.value.trustedApps
        return appToScan(active, visible, ignoredApps + trusted)
    }

    /** Going home doesn't close these, so blaming them would cover the screen again and again. */
    private fun AccessibilityWindowInfo.isFloatingVideo() =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isInPictureInPictureMode

    private fun foregroundApp(): String? = rootInActiveWindow?.packageName?.toString()

    private suspend fun capture(): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ScreenshotTaker(this).screen()
        else withContext(Dispatchers.Default) { ScreenCaptureService.running.value?.takeFrame() }

    /** Home screens and system settings stay reachable, so protection can always be turned off. */
    private fun findIgnoredApps(): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launchers = packageManager.queryIntentActivities(home, PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo.packageName }
        return launchers.toSet() + setOf(packageName, "com.android.systemui", "com.android.settings")
    }

    companion object {
        private const val TAG = "FarajProtection"

        @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        val canBlur get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

        /** Android rejects accessibility screenshots taken less than 333 ms apart. */
        private const val MIN_INTERVAL_MS = 350L
        private const val IDLE_INTERVAL_MS = 1_000L
        private const val RETRY_LOAD_MS = 15_000L
        private const val COVER_MS = 3_000L
        private const val BACK_INTERVAL_MS = 400L
        private const val MAX_BACK_PRESSES = 6
        private const val HOME_ANIMATION_MS = 600L

        /** Set by the setup dialog so the user lands back in it. Main thread only. */
        var returnToAppWhenEnabled = false

        /** Treats the next scan as a detection. Only the debug build's receiver sets this. */
        @Volatile
        @VisibleForTesting
        var simulateDetection = false

        private val _connected = MutableStateFlow(false)
        private var instance: ProtectionService? = null

        /** Really switches the service off in Android's settings. Only the user can undo it. */
        fun turnOff() {
            instance?.disableSelf()
        }

        val connected: StateFlow<Boolean> = _connected.asStateFlow()
    }
}
