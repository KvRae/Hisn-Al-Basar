package com.kvrae.hisn.data.detection

import android.graphics.Bitmap
import com.kvrae.hisn.domain.detection.Region
import kotlin.math.abs

/** A tiny averaged copy of a frame, just detailed enough to tell whether something visible changed. */
class FrameFingerprint(private val width: Int, private val height: Int, private val pixels: IntArray) {

    /** The part of a [frameWidth] x [frameHeight] frame that changed since [old], or null. */
    fun changedArea(old: FrameFingerprint, frameWidth: Int, frameHeight: Int): Region? =
        changeSince(old)?.let {
            Region(
                it.left * frameWidth / width, it.top * frameHeight / height,
                (it.right * frameWidth + width - 1) / width,
                (it.bottom * frameHeight + height - 1) / height,
            )
        }

    /** The averaged colour at [x], [y] of a [frameWidth] x [frameHeight] frame, or null outside of it. */
    fun colourAt(x: Int, y: Int, frameWidth: Int, frameHeight: Int): Int? =
        if (x !in 0 until frameWidth || y !in 0 until frameHeight) null
        else pixels[y * height / frameHeight * width + x * width / frameWidth]

    /**
     * This fingerprint, but with the old colours wherever nothing noticeable changed. Otherwise a
     * picture could fade in too slowly to ever count as a change.
     */
    fun keepingUnchanged(old: FrameFingerprint): FrameFingerprint {
        if (width != old.width || height != old.height) return this
        return FrameFingerprint(width, height, IntArray(pixels.size) { i ->
            if (differs(pixels[i], old.pixels[i])) pixels[i] else old.pixels[i]
        })
    }

    /**
     * The area that differs from [old], in fingerprint pixels, or null if nothing that could be a
     * picture changed. A blinking text cursor, for example, is too thin to be one.
     */
    private fun changeSince(old: FrameFingerprint): Region? {
        if (width != old.width || height != old.height) return Region(0, 0, width, height)
        var left = width
        var top = height
        var right = 0
        var bottom = 0
        for (i in pixels.indices) if (differs(pixels[i], old.pixels[i])) {
            left = minOf(left, i % width)
            right = maxOf(right, i % width + 1)
            top = minOf(top, i / width)
            bottom = maxOf(bottom, i / width + 1)
        }
        if (right - left < MIN_PICTURE || bottom - top < MIN_PICTURE) return null
        return Region(left, top, right, bottom)
    }

    private fun differs(a: Int, b: Int) =
        abs((a shr 16 and 0xFF) - (b shr 16 and 0xFF)) > TOLERANCE ||
            abs((a shr 8 and 0xFF) - (b shr 8 and 0xFF)) > TOLERANCE ||
            abs((a and 0xFF) - (b and 0xFF)) > TOLERANCE

    companion object {
        /** Per colour channel, out of 255. Hides compression noise but not a new thumbnail. */
        private const val TOLERANCE = 8
        private const val MIN_SHORT_SIDE = 45

        /** About 48 px on a phone screen, which is smaller than anything the model can recognise. */
        private const val MIN_PICTURE = 3

        fun of(frame: Bitmap): FrameFingerprint {
            // Halving averages every pixel; shrinking in one go would skip most of them.
            var small = frame
            while (minOf(small.width, small.height) / 2 >= MIN_SHORT_SIDE) {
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
