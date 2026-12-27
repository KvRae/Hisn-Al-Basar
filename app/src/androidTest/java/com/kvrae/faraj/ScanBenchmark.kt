package com.kvrae.faraj

import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.LiteRtException
import com.kvrae.faraj.data.detection.NsfwClassifier
import com.kvrae.faraj.data.detection.PlayServicesEnvironment
import com.kvrae.faraj.domain.detection.scanRegions
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

/** Logs full-screen scan times under the tag FarajBench. */
@RunWith(AndroidJUnit4::class)
class ScanBenchmark {
    @Test fun cpu() = measure(Accelerator.CPU)
    @Test fun gpu() = measure(Accelerator.GPU)

    private fun measure(accelerator: Accelerator) = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val screen = context.resources.displayMetrics
        val bitmap = Bitmap.createBitmap(screen.widthPixels, screen.heightPixels, Bitmap.Config.ARGB_8888)
        val start = SystemClock.elapsedRealtime()
        val environment = PlayServicesEnvironment.get(context)
        val ready = SystemClock.elapsedRealtime()
        val classifier = try {
            NsfwClassifier(context, accelerator, environment)
        } catch (e: LiteRtException) {
            Log.i(TAG, "$accelerator unavailable: ${e.message}")
            return@runBlocking
        }
        classifier.use {
            val loaded = SystemClock.elapsedRealtime()
            Log.i(TAG, "$accelerator environment=${ready - start}ms load=${loaded - ready}ms")
            for (thorough in listOf(false, true)) {
                val regions = scanRegions(bitmap.width, bitmap.height, thorough)
                val times = List(15) {
                    val t = SystemClock.elapsedRealtime()
                    regions.forEach { region -> classifier.classify(bitmap, region) }
                    SystemClock.elapsedRealtime() - t
                }.sorted()
                Log.i(TAG, "$accelerator regions=${regions.size} median=${times[7]}ms min=${times.first()}ms max=${times.last()}ms")
            }
        }
    }

    private companion object { const val TAG = "FarajBench" }
}
