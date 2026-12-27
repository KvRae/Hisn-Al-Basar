package com.kvrae.faraj.blocking

import android.graphics.Bitmap
import com.kvrae.faraj.domain.detection.Region

/** A tiny copy of part of the screen; stretched back to full size, it is a blur. */
class BlurPatch(val region: Region, val tiny: Bitmap) {
    companion object {
        private const val CELLS = 5

        fun of(frame: Bitmap, region: Region): BlurPatch {
            var part = Bitmap.createBitmap(
                frame, region.left, region.top, region.right - region.left, region.bottom - region.top
            )
            // Halving averages all pixels, so no recognisable detail is left.
            while (minOf(part.width, part.height) >= CELLS * 2) {
                part = Bitmap.createScaledBitmap(part, part.width / 2, part.height / 2, true)
            }
            return BlurPatch(region, part)
        }
    }
}
