package com.kvrae.faraj

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.ai.edge.litert.Accelerator
import com.kvrae.faraj.data.detection.NsfwClassifier
import com.kvrae.faraj.data.detection.PlayServicesEnvironment
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Compares the phone's CPU output with the output of the same model on desktop LiteRT. */
@RunWith(AndroidJUnit4::class)
class ClassifierGoldenTest {
    @Test fun matchesDesktopOutput() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val gradient = FloatArray(NsfwClassifier.INPUT_SIZE) { i ->
            val x = i / 3 % 224
            val y = i / 3 / 224
            when (i % 3) {
                0 -> x / 223f
                1 -> y / 223f
                else -> (x + y) / 446f
            }
        }
        val environment = PlayServicesEnvironment.get(context)
        NsfwClassifier(context, Accelerator.CPU, environment).use {
            assertArrayEquals(
                floatArrayOf(.049797f, .009908f, .940271f, .000014f, .00001f),
                it.infer(gradient), 0.01f
            )
        }
    }
}
