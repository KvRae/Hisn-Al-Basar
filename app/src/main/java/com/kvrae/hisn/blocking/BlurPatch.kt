package com.kvrae.hisn.blocking

import android.graphics.Bitmap
import com.kvrae.hisn.domain.detection.BlurStrength
import com.kvrae.hisn.domain.detection.Region

/**
 * A tiny copy of part of the screen; stretched back to full size, it is a blur. It moves along with
 * the page unless it [stays].
 */
class BlurPatch(val region: Region, val tiny: Bitmap, val stays: Boolean = false) {

    companion object {
        fun of(frame: Bitmap, region: Region, strength: BlurStrength = BlurStrength.MEDIUM, stays: Boolean = false): BlurPatch {
            var part = Bitmap.createBitmap(
                frame, region.left, region.top, region.right - region.left, region.bottom - region.top
            )
            // Halving averages all pixels, so no recognisable detail is left.
            while (minOf(part.width, part.height) >= strength.cells * 2) {
                part = Bitmap.createScaledBitmap(part, part.width / 2, part.height / 2, true)
            }
            val shorter = minOf(part.width, part.height)
            if (shorter > strength.cells) part = Bitmap.createScaledBitmap(
                part, part.width * strength.cells / shorter, part.height * strength.cells / shorter, true
            )
            return BlurPatch(region, part, stays)
        }
    }
}
