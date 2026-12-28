package com.kvrae.hisn.blocking

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.View
import android.view.WindowManager

/** Opaque full-screen cover. Call on the main thread. */
class CoverOverlay(private val service: AccessibilityService) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private var view: View? = null

    /** With the [verse] about lowering the gaze, or only the message. */
    fun show(message: CharSequence, verse: Boolean) {
        if (view != null) return
        val cover = coverView(service, message, verse)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        try {
            windowManager.addView(cover, params)
            view = cover
        } catch (e: WindowManager.BadTokenException) {
            Log.e("HisnCover", "Could not show cover", e) // the caller still goes home
        }
    }

    fun hide() {
        view?.let(windowManager::removeView)
        view = null
    }
}
