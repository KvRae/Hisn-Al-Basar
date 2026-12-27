package com.kvrae.faraj

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kvrae.faraj.data.detection.FrameFingerprint
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FrameFingerprintTest {
    private fun screen(w: Int = 720, h: Int = 1600, draw: Canvas.(Paint) -> Unit = {}): FrameFingerprint {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply { drawColor(Color.WHITE); draw(Paint()) }
        return FrameFingerprint.of(bitmap)
    }

    @Test fun sameScreenLooksTheSame() = assertEquals(true, screen().looksLike(screen()))

    @Test fun rotationIsAChange() = assertEquals(false, screen().looksLike(screen(1600, 720)))

    /** A 40 px picture is far smaller than anything the model can recognise. */
    @Test fun smallPictureIsAChangeAnywhere() {
        val blank = screen()
        for (x in 0..680 step 85) for (y in 0..1560 step 195) {
            val picture = screen { paint ->
                paint.color = Color.rgb(200, 150, 120)
                drawRect(x.toFloat(), y.toFloat(), x + 40f, y + 40f, paint)
            }
            assertEquals("at $x,$y", false, blank.looksLike(picture))
        }
    }
}
