package com.kvrae.hisn.capture

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.ScreenshotResult
import android.accessibilityservice.AccessibilityService.TakeScreenshotCallback
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.util.Log
import android.view.Display
import android.view.WindowManager
import android.view.accessibility.AccessibilityWindowInfo
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Takes screenshots through the accessibility service. The images only ever exist in memory. */
@RequiresApi(Build.VERSION_CODES.R)
class ScreenshotTaker(private val service: AccessibilityService) {

    /** Everything on the screen, or null if Android refused. */
    suspend fun screen(): Bitmap? =
        awaitShot { service.takeScreenshot(Display.DEFAULT_DISPLAY, service.mainExecutor, it) }
            .result?.toBitmap()

    /**
     * The screen as it is behind our own patches, put together from its windows. Null if a window
     * can't be captured right now.
     */
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    suspend fun screenWithoutOverlays(): Bitmap? {
        val screen = service.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        val shots = capture(windowsWorthScanning(screen))
        if (shots.isEmpty() || shots.any { (_, shot) -> shot.failed }) {
            shots.forEach { (_, shot) -> shot.result?.hardwareBuffer?.close() }
            return null
        }
        return combine(screen, shots)
    }

    /** Visible windows with their position, from back to front. */
    private fun windowsWorthScanning(screen: Rect): List<Pair<Int, Rect>> = service.windows
        .sortedBy { it.layer }
        .map { it to Rect().also(it::getBoundsInScreen) }
        .filter { (window, bounds) ->
            when (window.type) {
                AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY -> false
                // Status and navigation bars aren't worth a capture; an open panel is.
                AccessibilityWindowInfo.TYPE_SYSTEM -> bounds.height() > screen.height() / 4
                else -> !bounds.isEmpty
            }
        }
        .map { (window, bounds) -> window.id to bounds }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private suspend fun capture(windows: List<Pair<Int, Rect>>): List<Pair<Rect, Shot>> =
        coroutineScope {
            windows.map { (id, bounds) ->
                bounds to async {
                    awaitShot { service.takeScreenshotOfWindow(id, service.mainExecutor, it) }
                }
            }.map { (bounds, shot) -> bounds to shot.await() }
        }

    private suspend fun combine(screen: Rect, shots: List<Pair<Rect, Shot>>): Bitmap =
        withContext(Dispatchers.Default) {
            val whole = Bitmap.createBitmap(screen.width(), screen.height(), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(whole)
            for ((bounds, shot) in shots) {
                val picture = shot.result?.toBitmap()
                // Protected windows, such as banking apps, stay black.
                if (picture == null) canvas.drawRect(bounds, Paint())
                else {
                    // Sheets and dialogs are captured with their shadow, which is as wide on each side.
                    val left = bounds.left - shadow(picture.width, bounds.width())
                    val top = bounds.top - shadow(picture.height, bounds.height())
                    canvas.drawBitmap(picture, left.toFloat(), top.toFloat(), null)
                    picture.recycle()
                }
            }
            whole
        }

    private fun shadow(captured: Int, window: Int) = ((captured - window) / 2).coerceAtLeast(0)

    private class Shot(val result: ScreenshotResult?, val error: Int = 0) {
        val failed
            get() = result == null &&
                error != AccessibilityService.ERROR_TAKE_SCREENSHOT_SECURE_WINDOW
    }

    /** Android sometimes never answers. Without a limit, checking would silently stop for good. */
    private suspend fun awaitShot(take: (TakeScreenshotCallback) -> Unit): Shot =
        withTimeoutOrNull(MAX_WAIT_MS) { requestShot(take) }
            ?: Shot(null).also { Log.w("HisnScreenshot", "No answer") }

    private suspend fun requestShot(take: (TakeScreenshotCallback) -> Unit): Shot =
        suspendCancellableCoroutine { continuation ->
            take(object : TakeScreenshotCallback {
                override fun onSuccess(screenshot: ScreenshotResult) {
                    if (continuation.isActive) continuation.resume(Shot(screenshot))
                    else screenshot.hardwareBuffer.close()
                }

                override fun onFailure(errorCode: Int) {
                    Log.w("HisnScreenshot", "Failed: $errorCode")
                    if (continuation.isActive) continuation.resume(Shot(null, errorCode))
                }
            })
        }

    private suspend fun ScreenshotResult.toBitmap(): Bitmap? = withContext(Dispatchers.Default) {
        hardwareBuffer.use { buffer ->
            val hardware = Bitmap.wrapHardwareBuffer(buffer, colorSpace)
            // The model needs readable pixels, and what is behind our patches is put back into them.
            hardware?.copy(Bitmap.Config.ARGB_8888, true).also { hardware?.recycle() }
        }
    }

    private companion object {
        const val MAX_WAIT_MS = 2_000L
    }
}
