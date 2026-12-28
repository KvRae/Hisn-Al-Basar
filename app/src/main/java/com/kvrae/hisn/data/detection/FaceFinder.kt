package com.kvrae.hisn.data.detection

import android.content.Context
import android.graphics.Bitmap
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.Environment
import com.kvrae.hisn.domain.detection.Box

/** Finds faces of any size. Not thread safe: use it on the same thread as [NsfwClassifier]. */
class FaceFinder(private val context: Context, private val environment: Environment) : AutoCloseable {
    private val portrait = lazy { Net(384, 832) }
    private val landscape = lazy { Net(832, 384) }

    /** The faces in [bitmap], a software bitmap, in its own pixels. */
    fun find(bitmap: Bitmap): List<Box> =
        (if (bitmap.height >= bitmap.width) portrait else landscape).value.find(bitmap)

    override fun close() {
        for (net in listOf(portrait, landscape)) if (net.isInitialized()) net.value.close()
    }

    private inner class Net(private val width: Int, private val height: Int) : AutoCloseable {
        private val model = ImageModel(
            context, environment, "faces_${height}x$width.tflite", Accelerator.CPU,
            width, height, blueFirst = true
        )

        fun find(bitmap: Bitmap): List<Box> {
            val scale = model.scaleOf(bitmap.whole)
            return decodeFaces(model.run(bitmap, bitmap.whole), width, height, THRESHOLD)
                .map { it.enlarged(scale) }
        }

        override fun close() = model.close()
    }

    private companion object {
        /**
         * Lower, it takes cloth and patterns for faces. A small face alone on the screen can score
         * less, but then [BodyFinder] usually still finds the person.
         */
        const val THRESHOLD = 0.5f
    }
}
