package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class PageLinesTest {
    private val width = 1080
    private val height = 2000

    /** Blocks of random colours, as smooth as a real page. */
    private fun page(seed: Int) = Random(seed).let { random -> List(PageLines.COLUMNS) { IntArray(500) { random.nextInt(0xFFFFFF) } } }

    private fun List<IntArray>.scrolledTo(top: Int, covered: List<Region> = emptyList()) =
        PageLines(width, height, map { column -> IntArray(height) { column[(it + top) / 20] } }, covered)

    @Test fun `finds the way although the app was vague about it`() {
        val page = page(1)
        assertEquals(-617, page.scrolledTo(817).wayFrom(page.scrolledTo(200), expected = -450))
        assertEquals(130, page.scrolledTo(70).wayFrom(page.scrolledTo(200), expected = 0))
    }

    @Test fun `what is covered does not count`() {
        val page = page(2)
        val patch = listOf(Region(0, 300, width, 1200))
        assertEquals(-200, page.scrolledTo(200, patch).wayFrom(page.scrolledTo(0, patch), expected = -100))
    }

    @Test fun `another page or a covered one does not tell`() {
        assertNull(page(3).scrolledTo(0).wayFrom(page(4).scrolledTo(0), expected = 0))
        val all = listOf(Region(0, 0, width, height))
        assertNull(page(3).scrolledTo(0, all).wayFrom(page(3).scrolledTo(0, all), expected = 0))
    }
}
