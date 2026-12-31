package com.kvrae.hisn.ui.opening

import androidx.compose.runtime.BroadcastFrameClock
import com.kvrae.hisn.ui.opening.OpeningStory.Stage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpeningStoryTest {
    /** Plays the opening at 50 frames a second and calls [onFrame] with the number of each frame until it returns false. */
    private fun play(onFrame: OpeningStory.(Int) -> Boolean) = runBlocking {
        val clock = BroadcastFrameClock()
        val story = OpeningStory()
        val play = launch(clock) { story.play("one two") }
        var frame = 0
        do {
            repeat(20) { yield() }
            clock.sendFrame(frame * 20_000_000L)
        } while (story.onFrame(frame++) && frame < 1_500)
        play.cancel()
    }

    private fun leavesWindowAt(skipAtLogo: Boolean): Int {
        var left = 0
        play {
            if (skipAtLogo && stage == Stage.LOGO) skip()
            left = it
            home.value == 1f
        }
        return left
    }

    @Test
    fun `nothing skips the family before they are seen`() =
        assertEquals(leavesWindowAt(skipAtLogo = false), leavesWindowAt(skipAtLogo = true))

    @Test
    fun `the gaze is lowered first, then the screen is covered`() = play {
        if (evening.gaze < 1f) assertEquals(0f, evening.covered)
        if (home.value < 1f) assertEquals(0f, evening.dark)
        home.value == 1f
    }

    @Test
    fun `a story skipped in the dark still ends in the light`() {
        var last = Evening(0f, 1f, 0f, 0f, 0f)
        play {
            if (evening.dark > .5f) skip()
            last = evening
            home.value > 0f
        }
        assertEquals(0f, last.dark)
        assertEquals(1f, last.lit)
    }

    @Test
    fun `the windows light up one after another`() {
        val half = Evening(0f, 0f, 1f, 1f, .5f)
        val lights = List(7) { half.light(it, 7) }
        assertTrue(lights.first() == 1f && lights.last() == 0f && lights == lights.sortedDescending())
        assertTrue(List(7) { half.copy(lit = 1f).light(it, 7) }.all { it == 1f })
    }

    @Test
    fun `whoever knows the story gets to the page without it`() = runBlocking {
        val clock = BroadcastFrameClock()
        val story = OpeningStory()
        val play = launch(clock) { story.playBriefly() }
        var frames = 0
        while (play.isActive && frames < 1_500) {
            // The search for the doorway of the page takes real time, and there is no page here.
            delay(2)
            clock.sendFrame(frames++ * 20_000_000L)
            assertTrue(story.stage != Stage.VERSE)
        }
        assertEquals(Stage.PAGE, story.stage)
        assertEquals(0f, story.near.value)
    }
}
