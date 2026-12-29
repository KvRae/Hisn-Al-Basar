package com.kvrae.hisn.blocking

import android.graphics.Bitmap
import com.kvrae.hisn.domain.detection.BlurStrength
import com.kvrae.hisn.domain.detection.Region

/**
 * A tiny copy of part of the screen; stretched back to full size, it is a blur. It moves along with
 * the page unless it [stays].
 */
class BlurPatch(val region: Region, val tiny: Bitmap, val stays: Boolean = false) {

    /** A patch for [area], a part of this one. It stays. */
    fun part(area: Region): BlurPatch? {
        val inside = Region(
            maxOf(area.left, region.left), maxOf(area.top, region.top),
            minOf(area.right, region.right), minOf(area.bottom, region.bottom)
        ).takeIf { it.right > it.left && it.bottom > it.top } ?: return null
        val left = (inside.left - region.left) * tiny.width / (region.right - region.left)
        val top = (inside.top - region.top) * tiny.height / (region.bottom - region.top)
        val width = (inside.right - inside.left) * tiny.width / (region.right - region.left)
        val height = (inside.bottom - inside.top) * tiny.height / (region.bottom - region.top)
        return BlurPatch(inside, Bitmap.createBitmap(tiny, left, top, maxOf(width, 1), maxOf(height, 1)), stays = true)
    }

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
