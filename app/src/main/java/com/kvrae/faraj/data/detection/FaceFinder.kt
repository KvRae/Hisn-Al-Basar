package com.kvrae.faraj.data.detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import com.google.ai.edge.litert.Environment
import com.google.ai.edge.litert.TensorBuffer
import com.kvrae.faraj.domain.detection.Region

/** Finds faces of any size. Not thread safe: use it on the same thread as [NsfwClassifier]. */
class FaceFinder(private val context: Context, private val environment: Environment) : AutoCloseable {
    private val portrait = lazy { Net(384, 832) }
    private val landscape = lazy { Net(832, 384) }

    /** The areas of [bitmap], a software bitmap, that show a person's face and its surroundings. */
    fun find(bitmap: Bitmap): List<Region> =
        (if (bitmap.height >= bitmap.width) portrait else landscape).value.find(bitmap)

    override fun close() {
        for (net in listOf(portrait, landscape)) if (net.isInitialized()) net.value.close()
    }

    private inner class Net(private val width: Int, private val height: Int) : AutoCloseable {
        private val model = CompiledModel.create(
            context.assets, "faces_${height}x$width.tflite",
            CompiledModel.Options(Accelerator.CPU), environment
        )
        private val inputs = mutableListOf<TensorBuffer>()
        private val outputs = mutableListOf<TensorBuffer>()
        private val small = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        private val canvas = Canvas(small)
        private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        private val pixels = IntArray(width * height)
        private val values = FloatArray(width * height * 3)

        init {
            try {
                inputs += model.createInputBuffers()
                outputs += model.createOutputBuffers()
            } catch (e: Exception) {
                close()
                throw e
            }
        }

        fun find(bitmap: Bitmap): List<Region> {
            val scale = minOf(width / bitmap.width.toFloat(), height / bitmap.height.toFloat())
            canvas.drawColor(Color.BLACK)
            canvas.drawBitmap(
                bitmap, null, RectF(0f, 0f, bitmap.width * scale, bitmap.height * scale), paint
            )
            small.getPixels(pixels, 0, width, 0, 0, width, height)
            var i = 0
            for (p in pixels) { // this model expects blue, green, red in 0..255
                values[i++] = (p and 0xFF).toFloat()
                values[i++] = (p shr 8 and 0xFF).toFloat()
                values[i++] = (p shr 16 and 0xFF).toFloat()
            }
            inputs[0].writeFloat(values)
            model.run(inputs, outputs)
            return decodeFaces(outputs[0].readFloat(), width, height, THRESHOLD)
                .mapNotNull { it.surroundings(scale, bitmap.width, bitmap.height) }
        }

        override fun close() {
            (inputs + outputs).forEach { it.close() }
            model.close()
        }
    }

    private companion object {
        /**
         * Low, because a missed picture is worse here than a blurred object. A small face alone on
         * the screen often scores below 0.5.
         */
        const val THRESHOLD = 0.25f
    }
}
