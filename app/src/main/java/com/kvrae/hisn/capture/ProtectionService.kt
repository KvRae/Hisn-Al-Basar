package com.kvrae.hisn.capture

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import com.kvrae.hisn.MainActivity
import com.kvrae.hisn.blocking.StripScroll
import com.kvrae.hisn.channel.strongLock
import com.kvrae.hisn.data.settings.SettingsStore
import com.kvrae.hisn.domain.detection.WarningLabels
import com.kvrae.hisn.domain.sites.OwnSites
import com.kvrae.hisn.hold.Hold
import com.kvrae.hisn.sites.AdultSites
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Android's entry point for protection. Nothing is scanned until the user has consented and
 * switched protection on; the work itself is done by [ScreenWatcher].
 *
 * Don't rename or move this class: Android stores its name, so protection would switch off on
 * every phone that updates.
 */
class ProtectionService : AccessibilityService() {
    private var scope: CoroutineScope? = null
    private var watcher: ScreenWatcher? = null
    private var lock: ((AccessibilityEvent) -> Unit)? = null

    override fun onServiceConnected() {
        stop()
        instance = this
        _connected.value = true
        val settings = SettingsStore.get(this)
        settings.update { it.copy(everStarted = true, breakUntil = 0) }
        if (returnToAppWhenEnabled) openApp()
        // Screens are checked again, so the other apps may go online.
        Hold.release(this)
        // Phone cleaners end the whole app, but Android only restarts this service by itself.
        Hold.resume(this)

        val isAdultSite = AdultSites.rule(this)
        val newWatcher = ScreenWatcher(
            this, settings, ScreenReader(this, WarningLabels(isAdultSite)::matches) { host ->
                isAdultSite(host) || OwnSites.block(settings.settings.value.ownSites, host)
            }
        )
        watcher = newWatcher
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also {
            lock = strongLock.watch(this, it)
            it.launch {
                settings.settings.map { s -> s.active }.distinctUntilChanged()
                    .collectLatest { active -> if (active) newWatcher.watch() }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event != null) lock?.invoke(event)
        // Our own blur also causes these, so they must not start a scan.
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            watcher?.onWindowsChanged()
            return
        }
        val app = event?.packageName?.toString()
        // Hisn never checks itself, and this runs on the thread that draws its pages.
        if (app == packageName && event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) watcher?.onPageOpened()
        // Text fields also report scrolling, while the user types.
        val scrolled = event?.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            event.className?.contains("EditText") != true
        if (scrolled && app != null) watcher?.onScroll(app, event.stripScroll())
        watcher?.onScreenChanged()
    }

    /** Set if this is about something that scrolls sideways. */
    private fun AccessibilityEvent.stripScroll(): StripScroll? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || scrollDeltaX == 0 || scrollDeltaY != 0) return null
        return StripScroll(scrollDeltaX) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) getSource(0) else source
        }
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

    private fun openApp() {
        returnToAppWhenEnabled = false
        startActivity(
            Intent(this, MainActivity::class.java)
                // Android's settings can lie on top of our page, in the same task.
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
    }

    private fun stop() {
        scope?.cancel()
        scope = null
        watcher = null
        lock = null
        _connected.value = false
        if (instance === this) instance = null
    }

    companion object {
        /** Set by the setup dialog so the user lands back in it. Main thread only. */
        var returnToAppWhenEnabled = false

        private val _connected = MutableStateFlow(false)
        private var instance: ProtectionService? = null

        val connected: StateFlow<Boolean> = _connected.asStateFlow()

        /** Really switches the service off in Android's settings. Only the user can undo it. */
        fun turnOff() {
            instance?.disableSelf()
        }
    }
}
