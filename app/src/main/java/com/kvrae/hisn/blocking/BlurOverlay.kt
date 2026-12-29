package com.kvrae.hisn.blocking

import android.accessibilityservice.AccessibilityService
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityWindowInfo
import androidx.annotation.RequiresApi
import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.protection.Shift

/**
 * Draws blurred patches over the screen while touches pass through to the app below.
 * Needs Android 14: only there can we capture the app without our own patches in the picture.
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
class BlurOverlay(private val service: AccessibilityService) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var view: PatchView? = null
    private var veil: View? = null
    private var nudge: Runnable? = null
    private var isVeiled = false

    /** How strong the live blur is right now. It fades in and out instead of jumping. */
    private var veilRadius = 0

    /** Where the page is. */
    private var moved = Shift.NONE
    private var ahead = Shift.NONE

    /** Where the keyboard is, if it is open. It must stay readable. */
    private var keyboard: Rect? = null

    /** A blurred copy of the whole screen, for when Android can't blur live. */
    private var page: BlurPatch? = null

    /** Shows [patches] made when the page was [at] there. */
    fun show(patches: List<BlurPatch>, page: BlurPatch, at: Shift) {
        this.page = page
        if (patches.isEmpty()) removePatches()
        else draw(patches, at)
        // Prepared ahead: a new window takes too long to appear once the page moves.
        if (veil == null) veil = View(service).takeIf { add(it, veilParams(radius = 0, size = 1)) }
        if (!isVeiled) return
        // The live blur stays until the patches are on the screen.
        afterOverlap {
            isVeiled = false
            veil?.let { setBlur(it, false) }
        }
    }

    /** Blurs the whole app. Android does this live, so it moves with the page. */
    fun veil() {
        val window = veil
        // The live blur always covers the whole screen, so also the keyboard.
        if (window == null || keyboard != null || !windowManager.isCrossWindowBlurEnabled) {
            handler.removeCallbacksAndMessages(null)
            draw(listOfNotNull(page), moved)
            if (isVeiled && window != null) setBlur(window, false)
            isVeiled = false
            return
        }
        isVeiled = true
        setBlur(window, true)
        // The patches stay until Android has switched the live blur on.
        afterOverlap { view?.draw(emptyList(), moved) }
    }

    /** Hides everything behind [cover], much more strongly than [veil], until the next [show]. */
    fun cover(cover: BlurPatch) {
        handler.removeCallbacksAndMessages(null)
        draw(listOf(cover), moved)
    }

    /** Moves the patches along with the page, which is [now] there and about to go [ahead]. */
    fun moveTo(now: Shift, ahead: Shift) {
        moved = now
        this.ahead = ahead
        view?.invalidate()
    }

    /** Call when a window opens, moves or closes. */
    fun onWindowsChanged() {
        val now = service.windows.find { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }
            ?.let { window -> Rect().also(window::getBoundsInScreen) }
        if (now == keyboard) return
        keyboard = now
        view?.invalidate()
        if (isVeiled && now != null) veil()
    }

    fun hide() {
        handler.removeCallbacksAndMessages(null)
        removePatches()
        removeVeil()
    }

    private fun draw(patches: List<BlurPatch>, at: Shift) {
        view = view ?: PatchView().takeIf { add(it, layoutParams()) }
        view?.draw(patches, at)
    }

    private fun removePatches() {
        view?.let(windowManager::removeView)
        view = null
    }

    /**
     * Fades the live blur in or out. Android can leave a blur change waiting until a window is laid
     * out again, so nudge it a few times after the last step: each nudge changes the size, and the
     * pixel, which is almost transparent either way.
     */
    private fun setBlur(window: View, blurred: Boolean, nudges: Int = NUDGES) {
        val goal = if (blurred) VEIL_RADIUS_DP else 0
        veilRadius += (goal - veilRadius).coerceIn(-VEIL_STEP_DP, VEIL_STEP_DP)
        val fading = veilRadius != goal
        val size = if (window.layoutParams.width == 1) 2 else 1
        windowManager.updateViewLayout(window, veilParams(veilRadius, size))
        window.setBackgroundColor(Color.argb(size, 0, 0, 0))
        window.removeCallbacks(nudge)
        if (fading || nudges > 0) {
            nudge = Runnable { setBlur(window, blurred, if (fading) nudges else nudges - 1) }
            window.postDelayed(nudge, NUDGE_MS)
        }
    }

    private fun removeVeil() {
        veil?.removeCallbacks(nudge)
        veil?.let(windowManager::removeView)
        veil = null
        veilRadius = 0
        isVeiled = false
    }

    /** Runs [step] once the previous change is on the screen, unless another one comes first. */
    private fun afterOverlap(step: () -> Unit) {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed(step, OVERLAP_MS)
    }

    /** A tiny window is enough: the blur behind it always covers the whole screen. */
    private fun veilParams(radius: Int, size: Int) = layoutParams().apply {
        width = size
        height = size
        if (radius > 0) {
            flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            blurBehindRadius = (radius * service.resources.displayMetrics.density).toInt()
        }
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

    /** Returns false if Android refused the window. */
    private fun add(window: View, params: WindowManager.LayoutParams): Boolean = try {
        window.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        windowManager.addView(window, params)
        true
    } catch (e: WindowManager.BadTokenException) {
        Log.e("HisnBlur", "Could not show the blur", e)
        false
    }

    private inner class PatchView : View(service) {
        private var patches = emptyList<BlurPatch>()
        private var madeAt = Shift.NONE
        private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        private val origin = IntArray(2)
        private val shape = Path()

        fun draw(patches: List<BlurPatch>, at: Shift) {
            this.patches = patches
            madeAt = at
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            getLocationOnScreen(origin)
            canvas.translate(-origin[0].toFloat(), -origin[1].toFloat())
            keyboard?.let(canvas::clipOutRect)
            val way = moved - madeAt
            for (patch in patches) {
                val area = if (patch.stays) patch.region.toRectF() else patch.region.after(way)
                val corner = minOf(area.width(), area.height()) / CORNER
                shape.rewind()
                shape.addRoundRect(area, corner, corner, Path.Direction.CW)
                canvas.save()
                canvas.clipPath(shape)
                canvas.drawBitmap(patch.tiny, null, area, paint)
                canvas.restore()
            }
        }
    }

    private fun Region.toRectF() = RectF(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())

    /** Where a patch belongs after the page went [way]. It reaches ahead, to where the page is by then. */
    private fun Region.after(way: Shift): RectF {
        val height = service.resources.displayMetrics.heightPixels
        val area = RectF(
            (left + way.x + minOf(ahead.x, 0)).toFloat(), (top + way.y + minOf(ahead.y, 0)).toFloat(),
            (right + way.x + maxOf(ahead.x, 0)).toFloat(), (bottom + way.y + maxOf(ahead.y, 0)).toFloat()
        )
        // Whoever was cut off by the edge of the screen goes on beyond it.
        if (way.y < 0 && bottom > height * (1 - EDGE)) area.bottom = maxOf(area.bottom, height.toFloat())
        if (way.y > 0 && top < height * EDGE) area.top = minOf(area.top, 0f)
        return area
    }

    private companion object {
        /** People this near to the edge of the screen are taken as cut off. Bars can be there too. */
        const val EDGE = .12f

        /**
         * Soft, so that scrolling stays pleasant: shapes and headlines can be followed, details of a
         * person can't. Once the page stops, the people on it get their much stronger patches.
         */
        const val VEIL_RADIUS_DP = 12
        const val VEIL_STEP_DP = 4

        /** Part of a patch that is rounded. More would show feet and the tops of heads. */
        const val CORNER = 10

        const val NUDGES = 3
        const val NUDGE_MS = 32L

        /** Patches and live blur overlap this long, so nothing is uncovered in between. */
        const val OVERLAP_MS = 200L
    }
}
