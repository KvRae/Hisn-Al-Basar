package com.kvrae.hisn.data.detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.Environment
import com.google.ai.edge.litert.LiteRtException
import com.kvrae.hisn.domain.detection.Box
import com.kvrae.hisn.domain.detection.joinBodies

/** Finds whole people, also from behind. Not thread safe: use it on the same thread as [FaceFinder]. */
class BodyFinder(context: Context, environment: Environment) : AutoCloseable {
    private val model = try {
        load(context, environment, Accelerator.GPU)
    } catch (e: LiteRtException) {
        Log.i("HisnEngine", "Finding bodies on the CPU", e)
        load(context, environment, Accelerator.CPU)
    }

    private fun load(context: Context, environment: Environment, accelerator: Accelerator) = ImageModel(
        context, environment, "bodies.tflite", accelerator, SIDE, SIDE,
        blueFirst = true, background = Color.rgb(114, 114, 114)
    )

    /**
     * The bodies in [bitmap], a software bitmap, in its own pixels. A phone screen is searched in
     * two halves, because people get too small when all of it is squeezed into a square.
     */
    fun find(bitmap: Bitmap): List<Box> {
        val all = bitmap.whole
        val first = when {
            all.height > all.width * LONG -> all.copy(bottom = all.height * HALF)
            all.width > all.height * LONG -> all.copy(right = all.width * HALF)
            else -> return joinBodies(findIn(bitmap, all), emptyList(), all)
        }
        val second = Box(
            1f, all.right - first.right, all.bottom - first.bottom, all.right, all.bottom
        )
        val shared = Box(1f, second.left, second.top, first.right, first.bottom)
        return joinBodies(findIn(bitmap, first), findIn(bitmap, second), shared)
    }

    private fun findIn(bitmap: Bitmap, part: Box): List<Box> {
        val scale = model.scaleOf(part)
        return decodeBodies(model.run(bitmap, part), SIDE, SIDE, THRESHOLD)
            .map { it.enlarged(scale, part.left, part.top) }
    }

    override fun close() = model.close()

    private companion object {
        const val SIDE = 416
        /** At 0.3, a third of the pages that show only clothes, or nobody at all, got a blur. */
        const val THRESHOLD = 0.5f

        /** Screens longer than this are searched in halves, which overlap by a tenth. */
        const val LONG = 1.3f
        const val HALF = 0.55f
    }
}
