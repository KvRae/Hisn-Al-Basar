package com.kvrae.hisn.blocking

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.animation.LinearInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.kvrae.hisn.R

/** Larger letters than this would push the verse off the screen. */
private const val MAX_FONT_SCALE = 1.3f
private const val ROOM_FOR_ARCH_DP = 700
private const val FADE_MS = 700L
private const val MS_PER_LETTER = 80L
private const val READ_MS = 4_000L

/** Says in one sentence why the screen is covered. */
fun messageCover(context: Context, message: Int): View = CoverPage(context).apply {
    arch(172, 200)
    words(message, 22, R.font.readex_pro_regular, Color.WHITE, above = 32)
}.root

/**
 * The verse about following desires (19:59), slowly, then what it means. The user chose it to be
 * felt and not just to pass by, so only a tap on the prayer for forgiveness ends it, once there was
 * time to read. The way back is always in sight; nothing of ours blames.
 */
fun verseCover(context: Context, onClose: () -> Unit): View {
    val page = CoverPage(context)
    if (context.resources.configuration.screenHeightDp >= ROOM_FOR_ARCH_DP) page.arch(112, 130)
    page.words(R.string.cover_message, 14, R.font.readex_pro_regular, context.getColor(R.color.cover_quiet), above = 12)
    val verse = page.words(R.string.sites_off_verse, 27, R.font.amiri_quran, Color.WHITE, above = 12)
    val source = page.words(
        R.string.sites_off_verse_source, 14, R.font.readex_pro_semibold,
        context.getColor(R.color.cover_source), above = 4
    )
    val meaning = page.words(R.string.sites_off_meaning, 17, R.font.readex_pro_regular, Color.WHITE, above = 20)
    val close = page.button(R.string.cover_forgive, onClose)

    val writing = verse.text.count(Char::isLetter) * MS_PER_LETTER
    verse.shown = 0f
    ValueAnimator.ofFloat(0f, 1f).apply {
        startDelay = FADE_MS
        duration = writing
        interpolator = LinearInterpolator()
        addUpdateListener { verse.shown = it.animatedValue as Float }
        start()
    }
    source.appear(FADE_MS + writing)
    meaning.appear(2 * FADE_MS + writing)
    close.appear(3 * FADE_MS + writing + READ_MS)
    return page.root
}

/** Not only an animation: with those switched off, there must still be time to read. */
private fun View.appear(after: Long) {
    visibility = View.INVISIBLE
    alpha = 0f
    postDelayed({
        visibility = View.VISIBLE
        animate().alpha(1f).duration = FADE_MS
    }, after)
}

private class CoverPage(private val context: Context) {
    private val column = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(px(28), px(32), px(28), px(32))
    }
    val root = ScrollView(context).apply {
        isFillViewport = true
        setBackgroundColor(Color.rgb(15, 46, 51))
        isClickable = true // swallow touches meant for the app underneath
        addView(column, MATCH_PARENT, WRAP_CONTENT)
    }

    fun arch(width: Int, height: Int) = column.addView(
        ImageView(context).apply { setImageResource(R.drawable.arch_open) }, px(width), px(height)
    )

    fun words(words: Int, size: Int, font: Int, colour: Int, above: Int) = RevealedText(context).apply {
        style(words, size, font, colour)
        setPadding(0, px(above), 0, 0)
        setLineSpacing(0f, if (font == R.font.amiri_quran) 1f else 1.2f)
        column.addView(this, MATCH_PARENT, WRAP_CONTENT)
    }

    fun button(words: Int, onClick: () -> Unit) = TextView(context).apply {
        style(words, 17, R.font.readex_pro_semibold, Color.rgb(15, 46, 51))
        setPadding(px(16), px(14), px(16), px(14))
        background = GradientDrawable().apply {
            cornerRadius = px(16).toFloat()
            setColor(context.getColor(R.color.cover_source))
        }
        setOnClickListener { onClick() }
        column.addView(this, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = px(28) })
    }

    private fun TextView.style(words: Int, size: Int, font: Int, colour: Int) {
        // The service itself may still have the phone's language instead of the chosen one.
        text = context.applicationContext.getString(words)
        val scale = resources.configuration.fontScale.coerceAtMost(MAX_FONT_SCALE)
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, size * scale)
        typeface = ResourcesCompat.getFont(context, font)
        gravity = Gravity.CENTER
        setTextColor(colour)
    }

    private fun px(size: Int) = (size * context.resources.displayMetrics.density).toInt()
}
