package com.kvrae.hisn.data.detection

import android.graphics.Bitmap
import com.kvrae.hisn.domain.detection.PictureEdges
import com.kvrae.hisn.domain.detection.Region

/** Finds the pictures on one [frame] of the screen, a software bitmap. */
class PictureFinder(private val frame: Bitmap) {
    private val edges by lazy {
        // Without a filter, colours stay exactly as the app painted them.
        val small = Bitmap.createScaledBitmap(frame, frame.width / STEP, frame.height / STEP, false)
        val colours = IntArray(small.width * small.height)
        small.getPixels(colours, 0, small.width, 0, 0, small.width, small.height)
        PictureEdges(colours, small.width, small.height)
    }

    /** The picture that [part] of the frame is in, or null if that can't be told. */
    fun around(part: Region): Region? = edges.around(
        Region(part.left / STEP, part.top / STEP, part.right / STEP, part.bottom / STEP)
    )?.let(::inFrame)

    /** All pictures that are large enough to judge. */
    fun all(): List<Region> =
        edges.all(leastSide = minOf(frame.width, frame.height) / LEAST_PART / STEP).map(::inFrame)

    /** One step more, or a thin line of the picture could be left. */
    private fun inFrame(found: Region) = Region(
        (found.left - 1).coerceAtLeast(0) * STEP, (found.top - 1).coerceAtLeast(0) * STEP,
        minOf((found.right + 1) * STEP, frame.width), minOf((found.bottom + 1) * STEP, frame.height)
    )

    private companion object {
        /** Only every so many pixels are looked at, in both directions. */
        const val STEP = 2

        /** Pictures narrower than this part of the screen are icons and faces beside names. */
        const val LEAST_PART = 6
    }
}
