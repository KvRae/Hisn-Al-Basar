package com.kvrae.faraj.blocking

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.annotation.ChecksSdkIntAtLeast
import com.kvrae.faraj.data.detection.ScanEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Keeps the blurred patches in step with the app they were made for. Use on the main thread. */
class PeopleBlur(service: AccessibilityService) {
    private val overlay = if (isSupported) BlurOverlay(service) else null
    private var blurredApp: String? = null

    /** Finds people in [frame] and covers them, if [app] is still showing by then. */
    suspend fun update(frame: Bitmap, app: String, isStillShowing: () -> Boolean) {
        val start = SystemClock.elapsedRealtime()
        val people = ScanEngine.findPeople(frame) ?: return
        val patches = withContext(Dispatchers.Default) { people.map { BlurPatch.of(frame, it) } }
        if (!isStillShowing()) return clear()
        if (isSupported) overlay?.show(patches)
        blurredApp = app
        Log.d(TAG, "Blurred ${patches.size} areas in ${SystemClock.elapsedRealtime() - start} ms")
    }

    /** Patches must not stay behind when another app opens. */
    fun clearUnlessFor(app: String?) {
        if (app != blurredApp) clear()
    }

    fun clear() {
        if (isSupported) overlay?.hide()
        blurredApp = null
    }

    companion object {
        private const val TAG = "FarajBlur"

        @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        val isSupported get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    }
}
