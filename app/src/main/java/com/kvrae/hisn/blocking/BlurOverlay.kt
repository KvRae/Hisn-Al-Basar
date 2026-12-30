package com.kvrae.hisn.blocking

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityWindowInfo
import androidx.annotation.RequiresApi
import com.kvrae.hisn.domain.detection.BlurStrength
import com.kvrae.hisn.domain.protection.Whereabouts

/**
 * Draws blurred patches over the screen while touches pass through to the app below.
 * With [blursLive], Android itself blurs the whole app while a page moves in a way we can't follow. That only
 * helps where we can capture the app without our own windows, so from Android 14 on.
 */
@RequiresApi(Build.VERSION_CODES.R)
class BlurOverlay(private val service: AccessibilityService, private val blursLive: Boolean) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var view: PatchView? = null
    private var veil: View? = null
    private var nudge: Runnable? = null
    private var isVeiled = false

    /** How strong the live blur is right now. It fades in and out instead of jumping. */
    private var veilRadius = 0

    /** How strong the live blur gets, in dp. */
    var veilGoal = BlurStrength.MEDIUM.veilDp

    /** Where the page is, and a strip in it. */
    private var moved = Whereabouts.START

    /** Where the keyboard is, if it is open. It must stay readable. */
    private var keyboard: Rect? = null

    /** A blurred copy of the whole screen, for when Android can't blur live. */
    private var page: BlurPatch? = null

    /** Shows [patches] made when everything was [at] there. */
    fun show(patches: List<BlurPatch>, page: BlurPatch, at: Whereabouts) {
        this.page = page
        // Also without patches: a new window would take too long to appear for the first person.
        draw(patches, at, gently = !isVeiled)
        // Prepared ahead: a new window takes too long to appear once the page moves.
        if (veil == null && blursLive) veil = View(service).takeIf { add(it, veilParams(radius = 0, size = 1)) }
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
        if (window == null || keyboard != null || !canBlurLive()) {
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

    private fun canBlurLive() =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && windowManager.isCrossWindowBlurEnabled

    /** Lets the patches vanish for a moment, and calls [onGone] once that has been handed to the screen. */
    fun lift(onGone: () -> Unit) {
        val view = view?.takeIf { it.isAttachedToWindow } ?: return onGone()
        view.viewTreeObserver.registerFrameCommitCallback(onGone)
        view.isLifted = true
    }

    fun putDown() {
        view?.isLifted = false
    }

    /** Hides everything behind [cover], much more strongly than [veil], until the next [show]. */
    fun cover(cover: BlurPatch) {
        handler.removeCallbacksAndMessages(null)
        draw(listOf(cover), moved)
    }

    /** Moves the patches along with everything, which is [now] there and soon [ahead]. */
    fun moveTo(now: Whereabouts, ahead: Whereabouts) {
        moved = now
        view?.moveTo(now, ahead)
    }

    /** Call when a window opens, moves or closes. */
    fun onWindowsChanged() {
        val now = service.windows.find { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }
            ?.let { window -> Rect().also(window::getBoundsInScreen) }
        if (now == keyboard) return
        keyboard = now
        view?.keyboard = now
        if (isVeiled && now != null) veil()
    }

    fun hide() {
        handler.removeCallbacksAndMessages(null)
        removePatches()
        removeVeil()
    }

    private fun draw(patches: List<BlurPatch>, at: Whereabouts, gently: Boolean = false) {
        view = view ?: PatchView(service).takeIf { add(it, layoutParams()) }?.also {
            it.keyboard = keyboard
            it.moveTo(moved, moved)
        }
        view?.draw(patches, at, gently)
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
        val goal = if (blurred) veilGoal else 0
        veilRadius += (goal - veilRadius).coerceIn(-veilGoal / VEIL_STEPS, veilGoal / VEIL_STEPS)
        val fading = veilRadius != goal
        val size = if (window.layoutParams.width == 1) 2 else 1
        windowManager.updateViewLayout(window, veilParams(veilRadius, size))
        window.setBackgroundColor(Color.argb(size, 0, 0, 0))
        window.removeCallbacks(nudge)
        if (fading || nudges > 0) {
            nudge = Runnable { setBlur(window, blurred, if (fading) nudges else nudges - 1) }
            window.postDelayed(nudge, if (fading) FADE_MS else NUDGE_MS)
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
        if (radius > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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

    private companion object {
        /** At most the lightest radius, so that every step changes something. */
        const val VEIL_STEPS = 8

        /** One step for each frame that the phone draws. */
        const val FADE_MS = 16L

        const val NUDGES = 3
        const val NUDGE_MS = 32L

        /** Patches and live blur overlap this long, so nothing is uncovered in between. */
        const val OVERLAP_MS = 200L
    }
}
