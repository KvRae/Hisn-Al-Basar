package com.kvrae.faraj.blocking

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.kvrae.faraj.R

/** The open arch and a kind word. This is a hard moment, so nothing here blames or alarms. */
fun coverView(context: Context, message: CharSequence): View {
    val dp = context.resources.displayMetrics.density
    val picture = ImageView(context).apply { setImageResource(R.drawable.arch_open) }
    val words = TextView(context).apply {
        text = message
        textSize = 22f
        typeface = ResourcesCompat.getFont(context, R.font.readex_pro_regular)
        gravity = Gravity.CENTER
        setLineSpacing(0f, 1.2f)
        setTextColor(Color.WHITE)
        setPadding(0, (32 * dp).toInt(), 0, 0)
    }
    return LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(Color.rgb(15, 46, 51))
        setPadding((32 * dp).toInt(), 0, (32 * dp).toInt(), 0)
        addView(picture, (172 * dp).toInt(), (200 * dp).toInt())
        addView(words)
        isClickable = true // swallow touches meant for the app underneath
    }
}
