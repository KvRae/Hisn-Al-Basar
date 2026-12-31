package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.protection.FilmWatch.Answer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FilmWatchTest {
    private val watch = FilmWatch()
    private val person = Region(300, 500, 700, 1200)
    private val video = Region(0, 400, 1080, 1500)

    private fun change(area: Region, now: Long) = watch.onChanged(area, listOf(person), 1080, 2400, now)

    @Test fun `a change elsewhere or of something small lifts nothing`() {
        assertEquals(Answer.NOTHING, change(Region(0, 1600, 1080, 2300), 0))
        assertEquals(Answer.NOTHING, change(Region(300, 500, 420, 620), 0))
    }

    @Test fun `a new picture lifts the patch once`() {
        assertEquals(Answer.LIFT, change(video, 0))
        watch.onLifted(0, hasChanged = true)
        assertEquals(Answer.LIFT, change(video, FilmWatch.FILM_MS + 1))
    }

    @Test fun `a film is covered as a whole instead of flickering`() {
        watch.onLifted(0, hasChanged = true)
        assertEquals(Answer.COVER, change(video, 500))
        assertEquals(video, watch.film)
        watch.onLifted(3_000, hasChanged = true)
        assertNull(watch.film)
        assertEquals(Answer.COVER, change(video, 3_500))
    }

    /** How long each look behind the patches took to come, for twelve looks. */
    private fun waits(hasChanged: Boolean): List<Long> {
        watch.onSawAll(0)
        var last = 0L
        return List(12) {
            var now = last
            while (!watch.isDue(now)) now += 100
            watch.onLifted(now, hasChanged)
            (now - last).also { last = now }
        }
    }

    @Test fun `a covered film is checked every few seconds, however long it is`() {
        assertEquals(FilmWatch.FIRST_LOOK_MS, waits(hasChanged = true).first())
        assertTrue(waits(hasChanged = true).all { it <= FilmWatch.LONGEST_FILM_MS })
    }

    @Test fun `a covered photo is checked less and less often, but never forgotten`() {
        val waits = waits(hasChanged = false)
        assertEquals(waits.sorted(), waits)
        assertEquals(FilmWatch.LONGEST_PHOTO_MS, waits.last())
    }

    @Test fun `the next page starts anew`() {
        watch.onLifted(0, hasChanged = true)
        change(video, 500)
        watch.onMoved(600)
        assertNull(watch.film)
        assertTrue(watch.isDue(600 + FilmWatch.FIRST_LOOK_MS))
    }
}
