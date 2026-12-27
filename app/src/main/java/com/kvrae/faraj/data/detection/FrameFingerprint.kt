package com.kvrae.faraj.data.detection

import android.graphics.Bitmap
import kotlin.math.abs

/** A tiny averaged copy of a frame, just detailed enough to tell whether something visible changed. */
class FrameFingerprint(private val width: Int, private val height: Int, private val pixels: IntArray) {

    fun looksLike(other: FrameFingerprint): Boolean {
        if (width != other.width || height != other.height) return false
        return pixels.indices.none { differs(pixels[it], other.pixels[it]) }
    }

    private fun differs(a: Int, b: Int) =
        abs((a shr 16 and 0xFF) - (b shr 16 and 0xFF)) > TOLERANCE ||
            abs((a shr 8 and 0xFF) - (b shr 8 and 0xFF)) > TOLERANCE ||
            abs((a and 0xFF) - (b and 0xFF)) > TOLERANCE

    companion object {
        /** Per colour channel, out of 255. Hides compression noise but not a new thumbnail. */
        private const val TOLERANCE = 8
        private const val MAX_SHORT_SIDE = 60

        fun of(frame: Bitmap): FrameFingerprint {
            // Halving averages every pixel; shrinking in one go would skip most of them.
            var small = frame
            while (minOf(small.width, small.height) > MAX_SHORT_SIDE) {
                val half = Bitmap.createScaledBitmap(small, small.width / 2, small.height / 2, true)
                if (small !== frame) small.recycle()
                small = half
            }
            val pixels = IntArray(small.width * small.height)
            small.getPixels(pixels, 0, small.width, 0, 0, small.width, small.height)
            return FrameFingerprint(small.width, small.height, pixels).also {
                if (small !== frame) small.recycle()
            }
        }
    }
}
