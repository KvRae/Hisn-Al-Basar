package com.kvrae.faraj

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kvrae.faraj.data.detection.FaceFinder
import com.kvrae.faraj.data.detection.PlayServicesEnvironment
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    /** One small picture alone on the screen is the hardest case, and depends on the scroll position. */
    @Test fun findsLonePictureWhileScrolling(): Unit = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val chat = instrumentation.context.assets.open("chat.png").use(BitmapFactory::decodeStream)
        val context = instrumentation.targetContext
        FaceFinder(context, PlayServicesEnvironment.get(context)).use { finder ->
            val last = finder.find(chat).maxBy { it.top }
            val edge = last.height * 0.6f // the picture around the face
            val row = Rect(0, (last.top - edge).toInt(), chat.width, (last.bottom + edge).toInt())
            val screen = Bitmap.createBitmap(chat.width, chat.height, Bitmap.Config.ARGB_8888)
            val positions = 180..600 step 7
            val missed = positions.count { y ->
                Canvas(screen).apply {
                    drawColor(Color.WHITE)
                    drawBitmap(chat, row, Rect(0, y, row.width(), y + row.height()), null)
                }
                finder.find(screen).isEmpty()
            }
            Log.i("FarajBench", "lone face missed at $missed of ${positions.count()} positions")
            assertTrue("missed at $missed positions", missed <= positions.count() / 10)
        }
    }
}
