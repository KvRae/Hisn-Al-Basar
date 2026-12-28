package com.kvrae.hisn.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonTest {
    private fun box(left: Int, top: Int, right: Int, bottom: Int) =
        Box(1f, left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())

    private val body = box(0, 0, 200, 600)
    private val face = box(70, 20, 130, 100)

    @Test fun coversTheBodyThatBelongsToAFace() {
        val person = peopleFrom(listOf(face), listOf(body), { 0.9f }, { null }).single()
        assertEquals(0.9f, person.woman)
        assertEquals(box(-10, -30, 210, 630), person.area)
    }

    @Test fun coversFacesWithoutBodyAndBodiesWithoutFace() {
        val people = peopleFrom(listOf(box(500, 100, 600, 200)), listOf(body), { 0.9f }, { null })
        assertEquals(box(455, 50, 645, 260), people[0].area)
        assertEquals(box(-10, -30, 210, 630), people[1].area)
        assertNull(people[1].woman)
    }

    @Test fun choosesTheBodyWithTheFaceAtItsTop() {
        val neighbour = box(60, -300, 400, 500)
        val people = peopleFrom(listOf(face), listOf(neighbour, body), { 0.9f }, { null })
        assertEquals(630f, people.single { it.woman != null }.area.bottom)
        assertEquals(540f, people.single { it.woman == null }.area.bottom)
    }

    @Test fun theBodyTellsWhenTheFaceCannot() {
        val behind = peopleFrom(emptyList(), listOf(body), { 0.9f }, { 0.1f }).single()
        assertEquals(0.1f, behind.woman)
        val tinyFace = peopleFrom(listOf(face), listOf(body), { null }, { 0.1f }).single()
        assertEquals(0.1f, tinyFace.woman)
        val clearFace = peopleFrom(listOf(face), listOf(body), { 0.9f }, { 0.1f }).single()
        assertEquals(0.9f, clearFace.woman)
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

    @Test fun leavesOutOnlyThoseItIsCertainOf() {
        fun someone(woman: Float?) = Person(body, woman)
        assertFalse(BlurTarget.WOMEN.includes(someone(0.05f)))
        assertTrue(BlurTarget.WOMEN.includes(someone(0.4f)))
        assertFalse(BlurTarget.MEN.includes(someone(0.95f)))
        assertTrue(BlurTarget.MEN.includes(someone(0.6f)))
        for (target in BlurTarget.entries) assertTrue(target.includes(someone(null)))
        // A body has to be clearer than a face.
        assertTrue(BlurTarget.WOMEN.includes(Person(body, 0.15f, byBody = true)))
        assertFalse(BlurTarget.WOMEN.includes(Person(body, 0.05f, byBody = true)))
        assertTrue(BlurTarget.MEN.includes(Person(body, 0.85f, byBody = true)))
        assertTrue(BlurTarget.EVERYONE.includes(someone(0.5f)))
    }
}
