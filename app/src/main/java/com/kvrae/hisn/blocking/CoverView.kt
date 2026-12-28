package com.kvrae.hisn.blocking

import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.kvrae.hisn.R

/** Larger letters than this would push the verse off the screen. */
private const val MAX_FONT_SCALE = 1.3f
private const val ROOM_FOR_ARCH_DP = 600

/**
 * The open arch, the [verse] about lowering the gaze (24:30) and a kind word. This is a hard moment,
 * so nothing of ours blames or alarms.
 */
fun coverView(context: Context, message: CharSequence, verse: Boolean): View {
    val dp = context.resources.displayMetrics.density
    fun px(size: Int) = (size * dp).toInt()
    fun words(words: CharSequence, size: Int, font: Int, colour: Int, above: Int) = TextView(context).apply {
        text = words
        val scale = context.resources.configuration.fontScale.coerceAtMost(MAX_FONT_SCALE)
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, size * scale)
        typeface = ResourcesCompat.getFont(context, font)
        gravity = Gravity.CENTER
        setTextColor(colour)
        setPadding(0, px(above), 0, 0)
    }
    return LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(Color.rgb(15, 46, 51))
        setPadding(px(28), 0, px(28), 0)
        if (!verse || context.resources.configuration.screenHeightDp >= ROOM_FOR_ARCH_DP) {
            val arch = ImageView(context).apply { setImageResource(R.drawable.arch_open) }
            if (verse) addView(arch, px(112), px(130)) else addView(arch, px(172), px(200))
        }
        if (verse) {
            addView(words(context.getString(R.string.verse), 25, R.font.amiri_quran, Color.WHITE, 16))
            // The service itself may still have the phone's language instead of the chosen one.
            val source = context.applicationContext.getString(R.string.verse_source)
            addView(words(source, 14, R.font.readex_pro_semibold, context.getColor(R.color.cover_source), 8))
        }
        addView(words(message, if (verse) 17 else 22, R.font.readex_pro_regular, Color.WHITE, 32).apply {
            setLineSpacing(0f, 1.2f)
        })
        isClickable = true // swallow touches meant for the app underneath
    }
}
