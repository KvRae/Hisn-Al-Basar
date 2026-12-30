package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.protection.FilmWatch.Answer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        watch.onLifted(0)
        assertEquals(Answer.LIFT, change(video, FilmWatch.FILM_MS + 1))
    }

    @Test fun `a film is covered as a whole instead of flickering`() {
        watch.onLifted(0)
        assertEquals(Answer.COVER, change(video, 500))
        assertEquals(video, watch.film)
        assertFalse(watch.isDue(500 + FilmWatch.LOOK_AGAIN_MS - 1))
        assertTrue(watch.isDue(500 + FilmWatch.LOOK_AGAIN_MS))
        watch.onLifted(9_000)
        assertNull(watch.film)
        assertEquals(Answer.COVER, change(video, 9_500))
    }

    @Test fun `a long film is lifted less and less often`() {
        watch.onLifted(0)
        change(video, 0)
        watch.onLifted(FilmWatch.LOOK_AGAIN_MS)
        change(video, FilmWatch.LOOK_AGAIN_MS)
        assertFalse(watch.isDue(2 * FilmWatch.LOOK_AGAIN_MS))
        assertTrue(watch.isDue(3 * FilmWatch.LOOK_AGAIN_MS))
    }

    @Test fun `the next page starts anew`() {
        watch.onLifted(0)
        change(video, 500)
        watch.onMoved()
        assertNull(watch.film)
        assertFalse(watch.isDue(60_000))
    }
}
