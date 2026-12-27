package com.kvrae.faraj.data.detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import com.google.ai.edge.litert.Environment
import com.google.ai.edge.litert.TensorBuffer
import com.kvrae.faraj.domain.detection.Region
import com.kvrae.faraj.domain.detection.Scores

private const val MODEL_ASSET = "nsfw_v1_2_0.tflite"
private const val SIDE = 224

/** Not thread safe: create, use and close it on a single background thread. */
class NsfwClassifier(
    context: Context,
    accelerator: Accelerator,
    environment: Environment,
) : AutoCloseable {
    private val model = CompiledModel.create(
        context.assets, MODEL_ASSET, CompiledModel.Options(accelerator), environment
    )
    private val inputs = mutableListOf<TensorBuffer>()
    private val outputs = mutableListOf<TensorBuffer>()

    private val tile = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(tile)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val target = Rect(0, 0, SIDE, SIDE)
    private val pixels = IntArray(SIDE * SIDE)
    private val input = FloatArray(INPUT_SIZE)

    init {
        try {
            inputs += model.createInputBuffers()
            outputs += model.createOutputBuffers()
            infer(input)
        } catch (e: Exception) {
            close()
            throw e
        }
    }

    /** [bitmap] must be a software bitmap. */
    fun classify(bitmap: Bitmap, region: Region): Scores {
        canvas.drawColor(android.graphics.Color.BLACK)
        val source = Rect(region.left, region.top, region.right, region.bottom)
        canvas.drawBitmap(bitmap, source, target, paint)
        tile.getPixels(pixels, 0, SIDE, 0, 0, SIDE, SIDE)
        var i = 0
        for (p in pixels) {
            input[i++] = (p shr 16 and 0xFF) / 255f
            input[i++] = (p shr 8 and 0xFF) / 255f
            input[i++] = (p and 0xFF) / 255f
        }
        return Scores.from(infer(input))
    }

    /** RGB values in 0..1, row by row. */
    fun infer(values: FloatArray): FloatArray {
        require(values.size == INPUT_SIZE)
        inputs[0].writeFloat(values)
        model.run(inputs, outputs)
        return outputs[0].readFloat()
    }

    override fun close() {
        (inputs + outputs).forEach { it.close() }
        model.close()
    }

    companion object {
        const val INPUT_SIZE = SIDE * SIDE * 3
    }
}
