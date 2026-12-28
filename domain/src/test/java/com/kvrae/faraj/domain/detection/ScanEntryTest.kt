package com.kvrae.faraj.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Test

class ScanEntryTest {
    private fun ids(vararg looks: Pair<String, Outcome>) = looks
        .mapIndexed { i, (app, outcome) -> ScanEntry(i.toLong(), app, 0, outcome) }
        .inShort().map { it.id }

    @Test fun looksInARowBecomeOne() = assertEquals(
        listOf(0L, 2L, 3L),
        ids("a" to Outcome.CLEAR, "a" to Outcome.CLEAR, "a" to Outcome.CLOSED, "b" to Outcome.CLEAR)
    )

    @Test fun aSecondLookIsNotShown() = assertEquals(
        listOf(1L), ids("a" to Outcome.LOOKED_AGAIN, "a" to Outcome.CLOSED, "a" to Outcome.LOOKED_AGAIN)
    )
}
