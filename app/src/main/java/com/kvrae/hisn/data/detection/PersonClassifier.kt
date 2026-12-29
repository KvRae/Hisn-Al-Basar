package com.kvrae.hisn.data.detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.Environment
import com.kvrae.hisn.domain.detection.Box
import com.kvrae.hisn.domain.detection.Look

/**
 * Looks at a whole person: is this somebody at all, and a woman or a man by the body and the clothes?
 * Not thread safe: use it on the same thread as [BodyFinder].
 */
class PersonClassifier(context: Context, environment: Environment) : AutoCloseable {
    private val model = ImageModel(
        context, environment, "person.tflite", Accelerator.CPU, SIDE, SIDE,
        blueFirst = false, background = Color.rgb(114, 114, 114)
    )

    /** What [area] looks like, or null if it is too small to tell. */
    fun lookAt(bitmap: Bitmap, area: Box): Look? {
        if (minOf(area.width, area.height) < SMALLEST) return null
        val (somebody, woman) = model.run(bitmap, area)
        return Look(somebody, woman)
    }

    override fun close() = model.close()

    private companion object {
        const val SIDE = 160
        const val SMALLEST = 32
    }
}
