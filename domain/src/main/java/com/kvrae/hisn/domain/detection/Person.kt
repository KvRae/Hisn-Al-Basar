package com.kvrae.hisn.domain.detection

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Someone on the screen. [woman] is the probability of a woman, or null if nothing tells. It comes
 * from the face, or if [byBody] from the body and the clothes, which say less.
 */
data class Person(val area: Box, val woman: Float?, val byBody: Boolean = false)

/** Whose pictures to blur. */
enum class BlurTarget {
    WOMEN, MEN, EVERYONE;

    /** Someone is left out only if the model is certain, because a missed picture is worse. */
    fun includes(person: Person): Boolean {
        val woman = person.woman ?: return true
        val certain = if (person.byBody) CERTAIN_BY_BODY else CERTAIN
        return when (this) {
            WOMEN -> woman > 1 - certain
            MEN -> woman < certain
            EVERYONE -> true
        }
    }

    private companion object {
        const val CERTAIN = 0.8f

        /** Measured without heads: 5% of women and 2% of men are left out although they shouldn't be. */
        const val CERTAIN_BY_BODY = 0.9f
    }
}

/**
 * Gives every face its body. A face without a body gets the area around it, and a body without a
 * face, such as someone seen from behind, is still a person. [faceOfWoman] judges a face, and
 * [bodyOfWoman] a body whose face is missing or too small.
 */
fun peopleFrom(
    faces: List<Box>, bodies: List<Box>, faceOfWoman: (Box) -> Float?, bodyOfWoman: (Box) -> Float?,
): List<Person> {
    val bodyOf = faces.associateWith { face -> bodies.filter { face.isIn(it) }.minByOrNull(face::distanceToHead) }
    val withFace = faces.map { face ->
        val head = face.withHairAndShoulders()
        val body = bodyOf[face]
        val area = body?.let { head and it.withMargin() } ?: head
        val woman = faceOfWoman(face)
        if (woman == null && body != null) Person(area, bodyOfWoman(body), byBody = true)
        else Person(area, woman)
    }
    return withFace + (bodies - bodyOf.values.filterNotNull().toSet()).map {
        Person(it.withMargin(), bodyOfWoman(it), byBody = true)
    }
}

/**
 * Combines the bodies found in two windows that share the area [shared]. Someone who crosses it is
 * found in both, as two parts.
 */
fun joinBodies(first: List<Box>, second: List<Box>, shared: Box): List<Box> {
    val rest = second.toMutableList()
    val joined = first.map { body ->
        val part = body.within(shared) ?: return@map body
        val other = rest.find { it.within(shared)?.overlap(part)?.let { o -> o > SAME } == true }
            ?: return@map body
        rest -= other
        body and other
    }
    return withoutParts(joined + rest)
}

/** Models sometimes also report just the legs or the upper body of someone. */
private fun withoutParts(bodies: List<Box>): List<Box> {
    val kept = mutableListOf<Box>()
    for (body in bodies.sortedByDescending { it.area }) {
        if (kept.none { it.shared(body) > INSIDE * body.area }) kept += body
    }
    return kept
}

private fun Box.isIn(body: Box) =
    centerX in body.left..body.right && centerY in body.top..body.bottom

/** Small if this face is where the head of [body] should be: at the top, in the middle. */
private fun Box.distanceToHead(body: Box) =
    abs(centerX - body.centerX) / body.width + abs(top - body.top) / body.height

private fun Box.withHairAndShoulders() = Box(
    score, left - width * 0.45f, top - height * 0.5f, right + width * 0.45f, bottom + height * 0.6f
)

/** Hands and feet often reach a little further than the model says. */
private fun Box.withMargin() = Box(
    score, left - width * MARGIN, top - height * MARGIN, right + width * MARGIN, bottom + height * MARGIN
)

private infix fun Box.and(other: Box) = Box(
    max(score, other.score),
    min(left, other.left), min(top, other.top), max(right, other.right), max(bottom, other.bottom)
)

private fun Box.within(area: Box): Box? = Box(
    score,
    max(left, area.left), max(top, area.top), min(right, area.right), min(bottom, area.bottom)
).takeIf { it.width > 0 && it.height > 0 }

private const val MARGIN = 0.05f
private const val SAME = 0.5f
private const val INSIDE = 0.85f
