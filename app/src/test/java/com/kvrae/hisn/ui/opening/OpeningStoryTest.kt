package com.kvrae.hisn.ui.opening

import androidx.compose.runtime.BroadcastFrameClock
import com.kvrae.hisn.ui.opening.OpeningStory.Stage
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpeningStoryTest {
    /** Plays the opening at 50 frames a second, tapping [taps] times at the start. Returns the frames at the window. */
    private fun framesAtWindow(taps: Int): Int = runBlocking {
        val clock = BroadcastFrameClock()
        val story = OpeningStory()
        val play = launch(clock) { story.play("one two") }
        repeat(taps) { yield(); story.skip() }
        var seen = 0
        for (frame in 1..1_500) {
            repeat(20) { yield() }
            clock.sendFrame(frame * 20_000_000L)
            if (story.stage == Stage.VERSE && story.home.value == 1f) seen++
            if (story.stage == Stage.VERSE && story.home.value < 1f) break
        }
        play.cancel()
        seen
    }

    @Test
    fun `the family is seen for almost two seconds`() = assertTrue(framesAtWindow(taps = 0) >= 90)

    @Test
    fun `tapping at the logo doesn't skip the family`() {
        assertTrue(framesAtWindow(taps = 1) >= 90)
        assertEquals(framesAtWindow(taps = 1), framesAtWindow(taps = 5))
    }
}
