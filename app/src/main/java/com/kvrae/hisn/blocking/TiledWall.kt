package com.kvrae.hisn.blocking

import android.content.Context
import android.graphics.Color
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.drawable.toDrawable
import com.kvrae.hisn.R

/** The dark ground with star tiles that the app has too, for the cover, which can't use Compose. */
fun tiledWall(context: Context): Drawable {
    val tile = ContextCompat.getDrawable(context, R.drawable.tiles_zellij)?.mutate()?.apply {
        setTint(Color.argb(153, 28, 74, 80))
    } ?: return ColorDrawable(DEEP)
    val tiles = tile.toBitmap().toDrawable(context.resources).apply {
        setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    return LayerDrawable(arrayOf(ColorDrawable(DEEP), tiles))
}

private val DEEP = Color.rgb(15, 46, 51)
