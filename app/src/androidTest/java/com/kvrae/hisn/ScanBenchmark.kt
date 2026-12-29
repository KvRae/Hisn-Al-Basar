package com.kvrae.hisn

import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kvrae.hisn.data.detection.NsfwClassifier
import com.kvrae.hisn.data.detection.ModelRuntime
import com.kvrae.hisn.domain.detection.scanRegions
import org.junit.Test
import org.junit.runner.RunWith

/** Logs full-screen scan times under the tag HisnBench. */
@RunWith(AndroidJUnit4::class)
class ScanBenchmark {
    @Test fun measure() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val screen = context.resources.displayMetrics
        val bitmap = Bitmap.createBitmap(screen.widthPixels, screen.heightPixels, Bitmap.Config.ARGB_8888)
        val start = SystemClock.elapsedRealtime()
        val environment = ModelRuntime.environment
        val ready = SystemClock.elapsedRealtime()
        NsfwClassifier(context, environment).use { classifier ->
            val loaded = SystemClock.elapsedRealtime()
            Log.i(TAG, "environment=${ready - start}ms load=${loaded - ready}ms")
            for (thorough in listOf(false, true)) {
                val regions = scanRegions(bitmap.width, bitmap.height, thorough)
                val times = List(15) {
                    val t = SystemClock.elapsedRealtime()
                    regions.forEach { region -> classifier.classify(bitmap, region) }
                    SystemClock.elapsedRealtime() - t
                }.sorted()
                Log.i(TAG, "regions=${regions.size} median=${times[7]}ms min=${times.first()}ms max=${times.last()}ms")
            }
        }
    }

    private companion object { const val TAG = "HisnBench" }
}
