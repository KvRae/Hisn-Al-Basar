package com.kvrae.faraj.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Test

class PersonTest {
    private fun box(left: Int, top: Int, right: Int, bottom: Int) =
        Box(1f, left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())

    private val body = box(0, 0, 200, 600)
    private val face = box(70, 20, 130, 100)

    @Test fun coversTheBodyThatBelongsToAFace() {
        val person = peopleFrom(listOf(face), listOf(body)).single()
        assertEquals(box(-10, -30, 210, 630), person)
    }

    @Test fun coversFacesWithoutBodyAndBodiesWithoutFace() {
        val people = peopleFrom(listOf(box(500, 100, 600, 200)), listOf(body))
        assertEquals(box(455, 50, 645, 260), people[0])
        assertEquals(box(-10, -30, 210, 630), people[1])
    }

    @Test fun choosesTheBodyWithTheFaceAtItsTop() {
        val neighbour = box(60, -300, 400, 500)
        val people = peopleFrom(listOf(face), listOf(neighbour, body))
        assertEquals(listOf(630f, 540f), people.map { it.bottom })
    }

    @Test fun joinsSomeoneCutInTwo() {
        val shared = box(0, 700, 700, 900)
        val top = box(100, 300, 300, 900)
        val legs = box(110, 700, 290, 1200)
        assertEquals(listOf(box(100, 300, 300, 1200)), joinBodies(listOf(top), listOf(legs), shared))
        val beside = box(400, 700, 600, 1200)
        assertEquals(setOf(top, beside), joinBodies(listOf(top), listOf(beside), shared).toSet())
    }

    @Test fun dropsPartsOfABody() {
        assertEquals(listOf(body), joinBodies(listOf(box(20, 300, 180, 590)), listOf(body), box(0, 900, 1, 901)))
    }
}
