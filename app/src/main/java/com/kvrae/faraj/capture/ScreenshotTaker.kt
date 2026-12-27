package com.kvrae.faraj.capture

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.ScreenshotResult
import android.accessibilityservice.AccessibilityService.TakeScreenshotCallback
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import android.view.Display
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/** Takes screenshots through the accessibility service. The images only ever exist in memory. */
@RequiresApi(Build.VERSION_CODES.R)
class ScreenshotTaker(private val service: AccessibilityService) {

    /** Everything on the screen, or null if Android refused. */
    suspend fun screen(): Bitmap? =
        awaitShot { service.takeScreenshot(Display.DEFAULT_DISPLAY, service.mainExecutor, it) }
            .result?.toBitmap()

    private class Shot(val result: ScreenshotResult?, val error: Int = 0)

    private suspend fun awaitShot(take: (TakeScreenshotCallback) -> Unit): Shot =
        suspendCancellableCoroutine { continuation ->
            take(object : TakeScreenshotCallback {
                override fun onSuccess(screenshot: ScreenshotResult) {
                    if (continuation.isActive) continuation.resume(Shot(screenshot))
                    else screenshot.hardwareBuffer.close()
                }

                override fun onFailure(errorCode: Int) {
                    Log.w("FarajScreenshot", "Failed: $errorCode")
                    if (continuation.isActive) continuation.resume(Shot(null, errorCode))
                }
            })
        }

    private suspend fun ScreenshotResult.toBitmap(): Bitmap? = withContext(Dispatchers.Default) {
        hardwareBuffer.use { buffer ->
            val hardware = Bitmap.wrapHardwareBuffer(buffer, colorSpace)
            // The model needs readable pixels.
            hardware?.copy(Bitmap.Config.ARGB_8888, false).also { hardware?.recycle() }
        }
    }
}
