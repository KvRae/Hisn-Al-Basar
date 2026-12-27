package com.kvrae.faraj.data.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.IOException

/** Loads a photo at a size that is safe for memory, or null if it can't be read. */
fun decodePhoto(context: Context, uri: Uri): Bitmap? = try {
    val resolver = context.contentResolver
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    options.inSampleSize = 1
    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 2400) {
        options.inSampleSize *= 2
    }
    options.inJustDecodeBounds = false
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
} catch (_: IOException) {
    null
}
