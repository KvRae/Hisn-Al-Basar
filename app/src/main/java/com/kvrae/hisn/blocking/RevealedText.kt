package com.kvrae.hisn.blocking

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.widget.TextView
import androidx.core.graphics.withClip

/**
 * Arabic that appears letter by letter from the right, each one fading in softly. The same as
 * WrittenText in the app, for the cover, which can't use Compose.
 */
@SuppressLint("AppCompatCustomView", "ViewConstructor")
class RevealedText(context: Context) : TextView(context) {
    private val edge = 56 * resources.displayMetrics.density
    private val fade = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }

    /** From 0, nothing, to 1, everything. */
    var shown = 1f
        set(value) {
            field = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        val lines = layout
        if (shown >= 1f || lines == null) return super.onDraw(canvas)
        val widths = List(lines.lineCount) { lines.getLineRight(it) - lines.getLineLeft(it) }
        var way = shown * (widths.sum() + edge)
        for ((line, lineWidth) in widths.withIndex()) {
            if (way <= 0f) return
            val top = (totalPaddingTop + lines.getLineTop(line)).toFloat()
            val bottom = (totalPaddingTop + lines.getLineBottom(line)).toFloat()
            val end = width.toFloat()
            if (way >= lineWidth + edge) canvas.withClip(0f, top, end, bottom) { super.onDraw(this) }
            else {
                val start = totalPaddingLeft + lines.getLineRight(line) - way
                fade.shader = LinearGradient(
                    start, 0f, start + edge, 0f, Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP
                )
                val saved = canvas.saveLayer(0f, top, end, bottom, null)
                super.onDraw(canvas)
                canvas.drawRect(0f, top, end, bottom, fade)
                canvas.restoreToCount(saved)
            }
            way -= lineWidth
        }
    }
}
