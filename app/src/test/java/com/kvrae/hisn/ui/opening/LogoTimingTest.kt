package com.kvrae.hisn.ui.opening

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogoTimingTest {
    private val moments = (0..100).map { LogoTiming.at(it / 100f) }

    @Test fun beginsWithNothing() = assertEquals(LogoTiming(0f, listOf(0f, 0f), 0f, listOf(0f, 0f, 0f)), moments.first())

    @Test fun endsWithTheWholeLogo() = assertEquals(LogoTiming(1f, listOf(1f, 1f), 1f, listOf(1f, 1f, 1f)), moments.last())

    @Test fun nothingEverGoesBack() = assertTrue(
        moments.map { it.pen + it.walls + it.ink + it.dots }.zipWithNext { before, after -> before.zip(after).all { (x, y) -> y >= x } }.all { it }
    )

    @Test fun aLoopWaitsItsTurnAndIsDoneWithTheRest() {
        assertEquals(0f, LogoTiming.inTurn(.3f, wait = .3f))
        assertEquals(1f, LogoTiming.inTurn(1f, wait = .3f))
    }

    @Test fun theLineComesBeforeTheInk() = assertTrue(moments.all { it.pen.min() >= it.ink })

    @Test fun theDotsComeLast() = assertTrue(moments.all { it.ink >= it.dots.max() })
}
