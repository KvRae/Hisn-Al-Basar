package com.kvrae.hisn.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonTest {
    private fun box(left: Int, top: Int, right: Int, bottom: Int, score: Float = 1f) =
        Box(score, left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())

    private val body = box(0, 0, 200, 600)
    private val face = box(70, 20, 130, 100)

    @Test fun coversTheBodyThatBelongsToAFace() {
        val person = peopleFrom(listOf(face), listOf(body), { 0.9f }, { null }).single()
        assertEquals(0.9f, person.woman)
        assertEquals(box(-20, -60, 220, 720), person.area)
    }

    @Test fun coversFacesWithoutBodyAndBodiesWithoutFace() {
        val people = peopleFrom(listOf(box(500, 100, 600, 200)), listOf(body), { 0.9f }, { null })
        assertEquals(box(455, 50, 645, 260), people[0].area)
        assertEquals(box(-20, -60, 220, 720), people[1].area)
        assertNull(people[1].woman)
    }

    @Test fun choosesTheBodyWithTheFaceAtItsTop() {
        val neighbour = box(60, -300, 400, 500)
        val people = peopleFrom(listOf(face), listOf(neighbour, body), { 0.9f }, { null })
        assertEquals(720f, people.single { it.woman != null }.area.bottom)
        assertEquals(660f, people.single { it.woman == null }.area.bottom)
    }

    @Test fun theBodyTellsWhenTheFaceCannot() {
        val behind = peopleFrom(emptyList(), listOf(body), { 0.9f }, { Look(1f, 0.1f) }).single()
        assertEquals(0.1f, behind.woman)
        val tinyFace = peopleFrom(listOf(face), listOf(body), { null }, { Look(1f, 0.1f) }).single()
        assertEquals(0.1f, tinyFace.woman)
    }

    @Test fun faceAndBodyDecideTogether() {
        fun woman(face: Float, body: Float) =
            peopleFrom(listOf(this.face), listOf(this.body), { face }, { Look(1f, body) }).single().woman!!
        assertEquals(0.5f, woman(0.9f, 0.1f), 0.001f)
        assertTrue(woman(0.6f, 0.05f) < 0.5f)
        assertTrue(woman(0.95f, 0.3f) > 0.5f)
        assertTrue(woman(1f, 0f) in 0f..1f)
    }

    @Test fun looksAtHeadAndShouldersWithoutABody() {
        val seen = mutableListOf<Box>()
        peopleFrom(listOf(box(500, 100, 600, 200)), emptyList(), { null }, { seen += it; null })
        assertEquals(listOf(box(455, 50, 645, 260)), seen)
    }

    @Test fun clothesAndThingsAreNotBlurred() {
        val shirt = peopleFrom(emptyList(), listOf(body), { null }, { Look(0.2f, 0.9f) }).single()
        for (target in BlurTarget.entries) assertFalse(target.includes(shirt))
        val doubtful = shirt.copy(somebody = 0.85f)
        assertFalse(BlurTarget.WOMEN.includes(doubtful))
        assertTrue(BlurTarget.EVERYONE.includes(doubtful))
    }

    @Test fun onlyAClearFaceIsSomebodyByItself() {
        fun somebody(score: Float) =
            peopleFrom(listOf(box(70, 20, 130, 100, score)), emptyList(), { 0.9f }, { Look(0.1f, 0.9f) }).single().somebody
        assertEquals(1f, somebody(0.95f))
        assertEquals(0.1f, somebody(0.6f))
    }

    @Test fun aClearFaceNeedsNoSecondLookForEveryone() {
        var looks = 0
        peopleFrom(listOf(face), emptyList(), { null }, { looks++; null }, tellApart = false)
        assertEquals(0, looks)
        peopleFrom(listOf(box(70, 20, 130, 100, 0.6f)), emptyList(), { null }, { looks++; null }, tellApart = false)
        assertEquals(1, looks)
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

    @Test fun goesByWhatIsMoreLikely() {
        fun someone(woman: Float?) = Person(body, woman)
        assertTrue(BlurTarget.WOMEN.includes(someone(0.6f)))
        assertFalse(BlurTarget.WOMEN.includes(someone(0.4f)))
        assertTrue(BlurTarget.MEN.includes(someone(0.4f)))
        assertFalse(BlurTarget.MEN.includes(someone(0.6f)))
        assertTrue(BlurTarget.EVERYONE.includes(someone(0.5f)))
        assertTrue(BlurTarget.EVERYONE.includes(someone(null)))
        for (target in listOf(BlurTarget.WOMEN, BlurTarget.MEN)) assertFalse(target.includes(someone(null)))
    }

    @Test fun womenAndMenAreChosenOneByOne() {
        for (target in BlurTarget.entries) assertEquals(target, BlurTarget.of(target.women, target.men))
        assertEquals(null, BlurTarget.of(women = false, men = false))
    }
}
