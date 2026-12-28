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
    private val radius = (VEIL_RADIUS_DP * service.resources.displayMetrics.density).toInt()
    private val params = layoutParams()
    private var view: PatchView? = null
    private var page: BlurPatch? = null

    /** [page] is a blurred copy of the whole screen, for phones that can't blur live. */
    fun show(patches: List<BlurPatch>, page: BlurPatch) {
        this.page = page
        if (patches.isEmpty()) hide() else draw(patches, blurBehind = 0)
    }

    /** Blurs everything below. Android does this live, so it moves with the page. */
    fun veil() {
        if (windowManager.isCrossWindowBlurEnabled) draw(emptyList(), blurBehind = radius)
        else draw(listOfNotNull(page), blurBehind = 0)
    }

    fun hide() {
        view?.let(windowManager::removeView)
        view = null
    }

    private fun draw(patches: List<BlurPatch>, blurBehind: Int) {
        val blurChanged = params.blurBehindRadius != blurBehind
        params.blurBehindRadius = blurBehind
        params.flags =
            if (blurBehind > 0) params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            else params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
        val old = view
        val current = old ?: add() ?: return
        if (old != null && blurChanged) windowManager.updateViewLayout(old, params)
        current.patches = patches
        current.invalidate()
    }

    private fun layoutParams() =
        WindowManager.LayoutParams(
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

    private fun add(): PatchView? {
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

    private companion object {
        /** Strong enough that a person can't be made out. */
        const val VEIL_RADIUS_DP = 30
    }
}
