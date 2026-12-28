package com.kvrae.faraj.data.detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import com.google.ai.edge.litert.Environment
import com.google.ai.edge.litert.TensorBuffer
import com.kvrae.faraj.domain.detection.Box

/** Runs a model that takes [width] x [height] pixels in 0..255. Not thread safe. */
class ImageModel(
    context: Context,
    environment: Environment,
    asset: String,
    accelerator: Accelerator,
    private val width: Int,
    private val height: Int,
    private val blueFirst: Boolean,
    private val background: Int = Color.BLACK,
) : AutoCloseable {
    private val model = CompiledModel.create(
        context.assets, asset, CompiledModel.Options(accelerator), environment
    )
    private val inputs = mutableListOf<TensorBuffer>()
    private val outputs = mutableListOf<TensorBuffer>()
    private val small = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(small)
    private val matrix = Matrix()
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

    /** How much [part] of a picture is shrunk to fit in. */
    fun scaleOf(part: Box) = minOf(width / part.width, height / part.height)

    /** [bitmap] must be a software bitmap; [part] may reach outside it. */
    fun run(bitmap: Bitmap, part: Box): FloatArray {
        val scale = scaleOf(part)
        matrix.setTranslate(-part.left, -part.top)
        matrix.postScale(scale, scale)
        canvas.drawColor(background)
        canvas.save()
        canvas.clipRect(0f, 0f, part.width * scale, part.height * scale)
        canvas.drawBitmap(bitmap, matrix, paint)
        canvas.restore()
        small.getPixels(pixels, 0, width, 0, 0, width, height)
        val (first, last) = if (blueFirst) 0 to 16 else 16 to 0
        var i = 0
        for (p in pixels) {
            values[i++] = (p shr first and 0xFF).toFloat()
            values[i++] = (p shr 8 and 0xFF).toFloat()
            values[i++] = (p shr last and 0xFF).toFloat()
        }
        inputs[0].writeFloat(values)
        model.run(inputs, outputs)
        return outputs[0].readFloat()
    }

    override fun close() {
        (inputs + outputs).forEach { it.close() }
        model.close()
    }
}

/** All of this picture. */
val Bitmap.whole get() = Box(1f, 0f, 0f, width.toFloat(), height.toFloat())
