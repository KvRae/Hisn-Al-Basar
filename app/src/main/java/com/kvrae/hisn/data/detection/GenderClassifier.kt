package com.kvrae.hisn.data.detection

import android.content.Context
import android.graphics.Bitmap
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.Environment
import com.kvrae.hisn.domain.detection.Box

/** Tells women from men by the face. Not thread safe: use it on the same thread as [FaceFinder]. */
class GenderClassifier(context: Context, environment: Environment) : AutoCloseable {
    private val model = ImageModel(
        context, environment, "gender.tflite", Accelerator.CPU, SIDE, SIDE, blueFirst = false
    )

    /** The probability that [face] is a woman's, or null if it is too small to tell. */
    fun womanAt(bitmap: Bitmap, face: Box): Float? {
        val size = maxOf(face.width, face.height)
        if (size < SMALLEST) return null
        val half = size * SHOWN / 2
        val around = Box(
            1f, face.centerX - half, face.centerY - half, face.centerX + half, face.centerY + half
        )
        return model.run(bitmap, around)[0]
    }

    override fun close() = model.close()

    private companion object {
        const val SIDE = 128

        /** How much is shown, in faces: some hair too. Measured to work best with [FaceFinder]. */
        const val SHOWN = 1.3f
        const val SMALLEST = 24
    }
}
