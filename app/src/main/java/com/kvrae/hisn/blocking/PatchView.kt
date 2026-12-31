package com.kvrae.hisn.blocking

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.SystemClock
import android.view.View
import androidx.annotation.RequiresApi
import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.detection.isAbout
import com.kvrae.hisn.domain.detection.settlingFrom
import com.kvrae.hisn.domain.protection.Shift
import com.kvrae.hisn.domain.protection.Whereabouts
import com.kvrae.hisn.domain.protection.after

/** Draws the patches where the page is now. Each new look at the page changes them a little, which it hides. */
@RequiresApi(Build.VERSION_CODES.R)
@SuppressLint("ViewConstructor")
class PatchView(context: Context) : View(context) {
    /** [before] is where the patch was, in the same place of the page. */
    private class Shown(val patch: BlurPatch, val before: Region)

    private var shown = emptyList<Shown>()
    private var leaving = emptyList<BlurPatch>()
    private var madeAt = Whereabouts.START
    private var leavingMadeAt = Whereabouts.START
    private var drawnSince = 0L

    private var moved = Whereabouts.START
    private var ahead = Whereabouts.START

    /** Stays uncovered. */
    var keyboard: Rect? = null
        set(value) {
            field = value
            invalidate()
        }

    /** Draws nothing for now. */
    var isLifted = false
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val origin = IntArray(2)
    private val shape = Path()

    /** Everything is [now] there, and will soon have gone [ahead]. */
    fun moveTo(now: Whereabouts, ahead: Whereabouts) {
        moved = now
        this.ahead = ahead
        if (shown.isNotEmpty() || leaving.isNotEmpty()) invalidate()
    }

    /** Shows only [patches], made when everything was [at] there. New ones appear at once. */
    fun draw(patches: List<BlurPatch>, at: Whereabouts, gently: Boolean = false) {
        val old = if (gently) shown.map { it.patch } else emptyList()
        val oldMadeAt = madeAt
        fun Region.now() = this + at.wayOf(this, oldMadeAt)
        fun BlurPatch.isStill(other: BlurPatch) = stays == other.stays && region.isAbout(other.region.now())
        shown = patches.map { new ->
            Shown(new, old.firstOrNull { it.isStill(new) }?.region?.now() ?: new.region)
        }
        leaving = old.filter { gone -> patches.none { gone.isStill(it) } }
        leavingMadeAt = madeAt
        madeAt = at
        drawnSince = SystemClock.uptimeMillis()
        invalidate()
    }

    private operator fun Region.plus(way: Shift) =
        Region(left + way.x, top + way.y, right + way.x, bottom + way.y)

    override fun onDraw(canvas: Canvas) {
        if (isLifted) return
        getLocationOnScreen(origin)
        canvas.translate(-origin[0].toFloat(), -origin[1].toFloat())
        keyboard?.let(canvas::clipOutRect)
        val part = ((SystemClock.uptimeMillis() - drawnSince) / SETTLE_MS).coerceAtMost(1f)
        paint.alpha = ((1 - part) * 255).toInt()
        for (patch in leaving) canvas.drawPatch(patch, patch.region, leavingMadeAt)
        paint.alpha = 255
        for (it in shown) canvas.drawPatch(it.patch, it.patch.region.settlingFrom(it.before, part), madeAt)
        if (part < 1) postInvalidateOnAnimation() else leaving = emptyList()
    }

    private fun Canvas.drawPatch(patch: BlurPatch, region: Region, madeAt: Whereabouts) {
        val way = moved.wayOf(patch.region, madeAt)
        val next = ahead.wayOf(patch.region, madeAt)
        val area = (if (patch.stays) region else region.after(way, next - way, resources.displayMetrics.heightPixels)).toRectF()
        val corner = minOf(minOf(area.width(), area.height()) / CORNER, MOST_CORNER_DP * resources.displayMetrics.density)
        shape.rewind()
        shape.addRoundRect(area, corner, corner, Path.Direction.CW)
        save()
        clipPath(shape)
        drawBitmap(patch.tiny, null, area, paint)
        restore()
    }

    private fun Region.toRectF() = RectF(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())

    private companion object {
        /** Part of a patch that is rounded. More would show feet and the tops of heads. */
        const val CORNER = 10
        const val MOST_CORNER_DP = 12

        const val SETTLE_MS = 160f
    }
}
