package com.kvrae.hisn.blocking

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.protection.PageLines
import com.kvrae.hisn.domain.protection.Shift
import com.kvrae.hisn.domain.protection.Whereabouts
import kotlin.math.abs

/**
 * Remembers what was behind our patches. Before Android 14, a screenshot shows the patches themselves, so what
 * was there is put back into it. Only ever in memory, and only as long as the patches are shown.
 */
class UnderPatches {
    private class Piece(val region: Region, val pixels: Bitmap)

    private var pieces = emptyList<Piece>()
    private var page: PageLines? = null

    /** Where everything was when the pieces were taken. */
    var takenAt = Whereabouts.START
        private set

    val isEmpty get() = pieces.isEmpty()
    val regions get() = pieces.map { it.region }

    /** [frame] must show what is behind the patches. */
    fun remember(frame: Bitmap, areas: List<Region>, at: Whereabouts) {
        pieces = areas.map {
            Piece(it, Bitmap.createBitmap(frame, it.left, it.top, it.right - it.left, it.bottom - it.top))
        }
        page = frame.lines(areas)
        takenAt = at
    }

    /**
     * Puts everything back where it is in [shot], a mutable picture of the screen taken when everything was [at] there.
     * False if the page can't be recognised, so nobody knows what is behind the patches now.
     */
    fun putBackInto(shot: Bitmap, at: Whereabouts, isStill: Boolean): Boolean {
        val expected = (at.page - takenAt.page).y
        // Only a page that stands still again is worth a closer look.
        val off = if (!isStill || at == takenAt) 0 else {
            val drawn = pieces.map { it.region.movedBy(at.wayOf(it.region, takenAt)) }
            val way = page?.let { shot.lines(drawn).wayFrom(it, expected) } ?: return false
            way - expected
        }
        val canvas = Canvas(shot)
        for (piece in pieces) {
            val way = at.wayOf(piece.region, takenAt)
            canvas.drawBitmap(piece.pixels, (piece.region.left + way.x).toFloat(), (piece.region.top + way.y + off).toFloat(), null)
        }
        return true
    }

    /** Whether [shot], which shows what is behind the patches, has something else there than what was remembered. */
    fun hasChanged(shot: Bitmap, at: Whereabouts): Boolean = at != takenAt || pieces.any { piece ->
        val points = (0 until POINTS * POINTS).map {
            (2 * (it % POINTS) + 1) * piece.pixels.width / (2 * POINTS) to (2 * (it / POINTS) + 1) * piece.pixels.height / (2 * POINTS)
        }
        points.count { (x, y) ->
            val before = piece.pixels.getPixel(x, y)
            val now = shot.getPixel(piece.region.left + x, piece.region.top + y)
            abs(Color.red(now) - Color.red(before)) + abs(Color.green(now) - Color.green(before)) +
                abs(Color.blue(now) - Color.blue(before)) > NOISE
        } > points.size / 10
    }

    private fun Region.movedBy(way: Shift) = Region(left + way.x, top + way.y, right + way.x, bottom + way.y)

    private fun Bitmap.lines(covered: List<Region>) = PageLines(width, height, List(PageLines.COLUMNS) { column ->
        IntArray(height).also { getPixels(it, 0, 1, PageLines.xOf(column, PageLines.COLUMNS, width), 0, 1, height) }
    }, covered)

    fun forget() {
        pieces = emptyList()
        page = null
    }

    private companion object {
        const val POINTS = 16

        /** Over all three colours. */
        const val NOISE = 40
    }
}
