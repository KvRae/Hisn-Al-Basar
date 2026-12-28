package com.kvrae.hisn.data.detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.Environment
import com.kvrae.hisn.domain.detection.Box

/**
 * Tells women from men by the body and the clothes, for pictures without a usable face, as shops
 * show them. Not thread safe: use it on the same thread as [BodyFinder].
 */
class BodyClassifier(context: Context, environment: Environment) : AutoCloseable {
    private val model = ImageModel(
        context, environment, "body_gender.tflite", Accelerator.CPU, SIDE, SIDE,
        blueFirst = false, background = Color.rgb(114, 114, 114)
    )

    /** The probability that [body] is a woman's, or null if it is too small to tell. */
    fun womanAt(bitmap: Bitmap, body: Box): Float? {
        if (minOf(body.width, body.height) < SMALLEST) return null
        return model.run(bitmap, body)[0]
    }

    override fun close() = model.close()

    private companion object {
        const val SIDE = 160
        const val SMALLEST = 32
    }
}
