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
import androidx.core.graphics.ColorUtils
import com.kvrae.hisn.R

/** Larger letters than this would push the verse off the screen. */
private const val MAX_FONT_SCALE = 1.3f
private const val ROOM_FOR_ARCH_DP = 700
private const val FADE_MS = 700L
private const val VERSE_MS_PER_LETTER = 80L
private const val PRAYER_MS_PER_LETTER = 50L
private const val READ_MS = 4_000L
private const val STEP_MS = 900L

/** Short prayers that a child may read too, and a verse that comforts: we were created weak (4:28). */
private val COMFORT = listOf(
    R.string.dua_firmness to R.string.dua_firmness_source,
    R.string.dua_guidance to R.string.dua_guidance_source,
    R.string.dua_mercy to R.string.dua_mercy_source,
    R.string.weakness_verse to R.string.weakness_verse_source,
)

/** Says why the app stays closed for a moment, with a short prayer or verse to spend it on. */
fun lockedCover(context: Context): View {
    val (text, source) = COMFORT.random()
    val page = CoverPage(context)
    page.arch(112, 130)
    page.message(R.string.cover_locked)
    page.written(text, source, PRAYER_MS_PER_LETTER)
    return page.root
}

/**
 * A [reminder], slowly. The user chose it to be felt and not just to pass by, so only a tap on the prayer for forgiveness ends it,
 * once there was time to read. The way back is always in sight; nothing of ours blames.
 */
fun reminderCover(context: Context, reminder: Reminder, onClose: () -> Unit): View {
    val page = CoverPage(context)
    val hasRoom = context.resources.configuration.screenHeightDp >= ROOM_FOR_ARCH_DP
    if (hasRoom && reminder.steps.isEmpty()) page.arch(112, 130)
    page.message(R.string.cover_message)
    var read = page.written(reminder.verse, reminder.source, VERSE_MS_PER_LETTER)
    for ((i, step) in reminder.steps.withIndex()) {
        page.step(step, i, reminder.steps.size).appear(read)
        read += STEP_MS
    }
    page.words(reminder.words, 17, R.font.readex_pro_regular, Color.WHITE, above = 20).appear(read)
    page.button(R.string.cover_forgive, onClose).appear(read + READ_MS)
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
        background = tiledWall(context)
        isClickable = true // swallow touches meant for the app underneath
        addView(column, MATCH_PARENT, WRAP_CONTENT)
    }

    fun arch(width: Int, height: Int) = column.addView(
        ImageView(context).apply { setImageResource(R.drawable.arch_open) }, px(width), px(height)
    )

    fun message(words: Int) =
        words(words, 14, R.font.readex_pro_regular, context.getColor(R.color.cover_quiet), above = 12)

    /** Writes [words] and then names their [source]. Returns after how long both can be read. */
    fun written(words: Int, source: Int, msPerLetter: Long): Long {
        val text = words(words, 27, R.font.amiri_quran, Color.WHITE, above = 12)
        val writing = text.text.count(Char::isLetter) * msPerLetter
        text.shown = 0f
        ValueAnimator.ofFloat(0f, 1f).apply {
            startDelay = FADE_MS
            duration = writing
            interpolator = LinearInterpolator()
            addUpdateListener { text.shown = it.animatedValue as Float }
            start()
        }
        words(source, 14, R.font.readex_pro_semibold, context.getColor(R.color.cover_source), above = 4)
            .appear(FADE_MS + writing)
        return 2 * FADE_MS + writing
    }

    fun words(words: Int, size: Int, font: Int, colour: Int, above: Int) = RevealedText(context).apply {
        style(words, size, font, colour)
        setPadding(0, px(above), 0, 0)
        setLineSpacing(0f, if (font == R.font.amiri_quran) 1f else 1.2f)
        column.addView(this, MATCH_PARENT, WRAP_CONTENT)
    }

    /** The first step is still in the light. Each one after it is darker and narrower, down to the last. */
    fun step(words: Int, index: Int, count: Int) = TextView(context).apply {
        val depth = index / (count - 1f)
        style(words, 16, R.font.readex_pro_semibold, if (index == 0) Color.rgb(15, 46, 51) else Color.WHITE)
        setPadding(px(12), px(9), px(12), px(9))
        background = GradientDrawable().apply {
            cornerRadius = px(12).toFloat()
            setColor(
                if (index == 0) context.getColor(R.color.cover_source)
                else ColorUtils.blendARGB(Color.rgb(122, 59, 74), Color.rgb(38, 18, 28), depth)
            )
        }
        val sides = px((44 * depth).toInt())
        column.addView(this, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            setMargins(sides, px(if (index == 0) 20 else 6), sides, 0)
        })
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
