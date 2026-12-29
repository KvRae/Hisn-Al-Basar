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

/** Draws the patches where the page is now. Each new look at the page changes them a little, which it hides. */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@SuppressLint("ViewConstructor")
class PatchView(context: Context) : View(context) {
    /** [before] is where the patch was, in the same place of the page. */
    private class Shown(val patch: BlurPatch, val before: Region)

    private var shown = emptyList<Shown>()
    private var leaving = emptyList<BlurPatch>()
    private var madeAt = Shift.NONE
    private var leavingMadeAt = Shift.NONE
    private var drawnSince = 0L

    private var moved = Shift.NONE
    private var ahead = Shift.NONE

    /** Stays uncovered. */
    var keyboard: Rect? = null
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val origin = IntArray(2)
    private val shape = Path()

    fun moveTo(now: Shift, ahead: Shift) {
        moved = now
        this.ahead = ahead
        if (shown.isNotEmpty() || leaving.isNotEmpty()) invalidate()
    }

    /** Shows only [patches], made when the page was [at] there. New ones appear at once. */
    fun draw(patches: List<BlurPatch>, at: Shift, gently: Boolean = false) {
        val old = if (gently) shown.map { it.patch } else emptyList()
        val way = at - madeAt
        fun BlurPatch.isStill(other: BlurPatch) = stays == other.stays && region.isAbout(other.region + way)
        shown = patches.map { new ->
            Shown(new, old.firstOrNull { it.isStill(new) }?.let { it.region + way } ?: new.region)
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
        getLocationOnScreen(origin)
        canvas.translate(-origin[0].toFloat(), -origin[1].toFloat())
        keyboard?.let(canvas::clipOutRect)
        val part = ((SystemClock.uptimeMillis() - drawnSince) / SETTLE_MS).coerceAtMost(1f)
        paint.alpha = ((1 - part) * 255).toInt()
        for (patch in leaving) canvas.drawPatch(patch, patch.region, moved - leavingMadeAt)
        paint.alpha = 255
        for (it in shown) canvas.drawPatch(it.patch, it.patch.region.settlingFrom(it.before, part), moved - madeAt)
        if (part < 1) postInvalidateOnAnimation() else leaving = emptyList()
    }

    private fun Canvas.drawPatch(patch: BlurPatch, region: Region, way: Shift) {
        val area = if (patch.stays) region.toRectF() else region.after(way)
        val corner = minOf(area.width(), area.height()) / CORNER
        shape.rewind()
        shape.addRoundRect(area, corner, corner, Path.Direction.CW)
        save()
        clipPath(shape)
        drawBitmap(patch.tiny, null, area, paint)
        restore()
    }

    private fun Region.toRectF() = RectF(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())

    /** Where a patch belongs after the page went [way]. It reaches ahead, to where the page is by then. */
    private fun Region.after(way: Shift): RectF {
        val height = resources.displayMetrics.heightPixels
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

        /** Part of a patch that is rounded. More would show feet and the tops of heads. */
        const val CORNER = 10

        const val SETTLE_MS = 160f
    }
}
