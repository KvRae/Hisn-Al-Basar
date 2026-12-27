package com.kvrae.faraj.blocking

import android.accessibilityservice.AccessibilityService
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.util.Log
import android.view.View
import android.view.WindowManager
import androidx.annotation.RequiresApi

/**
 * Draws blurred patches over the screen while touches pass through to the app below.
 * Needs Android 14: only there can we capture the app without our own patches in the picture.
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
class BlurOverlay(private val service: AccessibilityService) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private var view: PatchView? = null

    fun show(patches: List<BlurPatch>) {
        if (patches.isEmpty()) return hide()
        val current = view ?: add() ?: return
        current.patches = patches
        current.invalidate()
    }

    fun hide() {
        view?.let(windowManager::removeView)
        view = null
    }

    private fun add(): PatchView? {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            fitInsetsTypes = 0
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        val added = PatchView()
        return try {
            windowManager.addView(added, params)
            added.also { view = it }
        } catch (e: WindowManager.BadTokenException) {
            Log.e("FarajBlur", "Could not show patches", e)
            null
        }
    }

    private inner class PatchView : View(service) {
        var patches = emptyList<BlurPatch>()
        private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        private val origin = IntArray(2)
        private val shape = Path()

        init {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }

        override fun onDraw(canvas: Canvas) {
            getLocationOnScreen(origin)
            canvas.translate(-origin[0].toFloat(), -origin[1].toFloat())
            for (patch in patches) {
                val area = with(patch.region) {
                    RectF(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())
                }
                val corner = minOf(area.width(), area.height()) / 4
                shape.rewind()
                shape.addRoundRect(area, corner, corner, Path.Direction.CW)
                canvas.save()
                canvas.clipPath(shape)
                canvas.drawBitmap(patch.tiny, null, area, paint)
                canvas.restore()
            }
        }
    }
}
