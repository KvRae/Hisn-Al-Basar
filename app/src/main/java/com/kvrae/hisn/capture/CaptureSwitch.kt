package com.kvrae.hisn.capture

import android.content.Context
import android.os.PowerManager
import com.kvrae.hisn.data.detection.ScanEngine
import com.kvrae.hisn.domain.detection.EngineState
import com.kvrae.hisn.domain.settings.SettingsRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * On Android 7 to 10, lets the screen be captured only while an app that may be checked is open. Looks by itself,
 * because a scan can take longer than the way to another app. Newer versions capture nothing between checks.
 */
class CaptureSwitch(
    context: Context, private val apps: VisibleApps, private val repository: SettingsRepository,
) {
    private val power = context.getSystemService(PowerManager::class.java)
    private val changes = Channel<Unit>(Channel.CONFLATED)

    /** Call when another app may have come to the front. */
    fun onWindowsChanged() {
        changes.trySend(Unit)
    }

    /** Follows the open app until cancelled, and captures nothing afterwards. Use on the main thread. */
    suspend fun run() {
        if (!ScreenCaptureService.isNeeded) return
        try {
            // Without the models nothing is checked, so there is nothing to capture for.
            ScanEngine.state.first { it == EngineState.Ready }
            while (true) {
                val app = if (power.isInteractive) apps.toScan(repository.settings.value.trustedApps) else null
                follow(app)
                withTimeoutOrNull(LOOK_EVERY_MS) { changes.receive() }
            }
        } finally {
            ScreenCaptureService.running.value?.pause()
        }
    }

    /** [app] is the one that may be checked now, if any. */
    fun follow(app: String?) {
        val capture = ScreenCaptureService.running.value ?: return
        if (app == null) capture.pause() else capture.resume()
    }

    private companion object {
        /** Not every phone tells about every change. */
        const val LOOK_EVERY_MS = 1_000L
    }
}
