package com.kvrae.faraj

import android.graphics.BitmapFactory
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kvrae.faraj.data.detection.FaceFinder
import com.kvrae.faraj.data.detection.PlayServicesEnvironment
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** chat.png is a drawn contact list with 12 round pictures (96, 72 and 56 px) from NASA photos. */
@RunWith(AndroidJUnit4::class)
class FaceFinderTest {
    @Test fun findsEveryProfilePicture(): Unit = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val chat = instrumentation.context.assets.open("chat.png").use(BitmapFactory::decodeStream)
        val context = instrumentation.targetContext
        FaceFinder(context, PlayServicesEnvironment.get(context)).use { finder ->
            assertEquals(12, finder.find(chat).size)
            val times = List(15) {
                val start = SystemClock.elapsedRealtime()
                finder.find(chat)
                SystemClock.elapsedRealtime() - start
            }.sorted()
            Log.i("FarajBench", "faces median=${times[7]}ms max=${times.last()}ms")
        }
    }
}
