package com.kvrae.hisn.data.detection

import android.content.Context
import android.graphics.Bitmap
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.Environment
import com.kvrae.hisn.domain.detection.Box
import com.kvrae.hisn.domain.detection.Region

/**
 * Judges what [NsfwClassifier] finds suspicious. That model is quick but takes many ordinary people
 * for porn; this one is slower and seldom does. Not thread safe: use it on the same thread.
 */
class SecondOpinion(context: Context, environment: Environment) : AutoCloseable {
    private val model = ImageModel(
        context, environment, "second_opinion.tflite", Accelerator.CPU, SIDE, SIDE, blueFirst = false
    )

    /** The probability that [region] of [bitmap], a software bitmap, shows something sexual. */
    fun on(bitmap: Bitmap, region: Region): Float = model.run(
        bitmap,
        Box(
            1f, region.left.toFloat(), region.top.toFloat(),
            region.right.toFloat(), region.bottom.toFloat()
        )
    )[0]

    override fun close() = model.close()

    private companion object {
        const val SIDE = 384
    }
}
