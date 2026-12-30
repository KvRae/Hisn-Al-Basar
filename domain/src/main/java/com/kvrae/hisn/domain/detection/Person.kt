package com.kvrae.hisn.domain.detection

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** What a whole person, or what was taken for one, looks like: the probabilities of [somebody] at all and of a [woman]. */
data class Look(val somebody: Float, val woman: Float)

/**
 * Someone on the screen. [woman] is the probability of a woman, from the face, the body and the clothes
 * together, or null if nothing tells. [somebody] is lower for clothes and things that only look like people.
 */
data class Person(val area: Box, val woman: Float?, val somebody: Float = 1f)

/** Whose pictures to blur. */
enum class BlurTarget(private val sureOfSomebody: Float) {
    WOMEN(0.8f), MEN(0.5f), EVERYONE(0.5f);

    /**
     * Goes by what is more likely. Leaving someone out only when the models were sure blurred three
     * of four pages that show only men, and hardly found more women. People too small to judge stay
     * clear for the same reason, unless everyone is blurred.
     */
    fun includes(person: Person): Boolean {
        if (person.somebody < sureOfSomebody) return false
        val woman = person.woman ?: return this == EVERYONE
        return when (this) {
            WOMEN -> woman >= 0.5f
            MEN -> woman < 0.5f
            EVERYONE -> true
        }
    }

    val women get() = this != MEN
    val men get() = this != WOMEN

    companion object {
        /** Null if nobody is to be blurred. */
        fun of(women: Boolean, men: Boolean): BlurTarget? = when {
            women && men -> EVERYONE
            women -> WOMEN
            men -> MEN
            else -> null
        }
    }
}

/**
 * Gives every face its body. A face without a body gets the area around it, and a body without a
 * face, such as someone seen from behind, is still a person. [faceOfWoman] judges a face, and [lookAt]
 * everything that can be seen of someone. Unless women and men must be told apart ([tellApart]), a clear
 * face needs no second look.
 */
fun peopleFrom(
    faces: List<Box>, bodies: List<Box>, faceOfWoman: (Box) -> Float?, lookAt: (Box) -> Look?,
    tellApart: Boolean = true,
): List<Person> {
    val bodyOf = faces.associateWith { face -> bodies.filter { face.isIn(it) }.minByOrNull(face::distanceToHead) }
    val withFace = faces.map { face ->
        val head = face.withHairAndShoulders()
        val body = bodyOf[face]
        val clear = face.score >= CLEAR_FACE
        val look = if (clear && !tellApart) null else lookAt(body ?: head)
        Person(
            area = body?.let { head and it.withMargin() } ?: head,
            woman = together(faceOfWoman(face), look?.woman),
            somebody = if (clear) 1f else look?.somebody ?: 1f
        )
    }
    return withFace + (bodies - bodyOf.values.filterNotNull().toSet()).map {
        val look = lookAt(it)
        Person(it.withMargin(), look?.woman, look?.somebody ?: 1f)
    }
}

/** Two opinions about the same person as one: the surer one weighs more. */
private fun together(first: Float?, second: Float?): Float? {
    if (first == null || second == null) return first ?: second
    fun odds(p: Float) = p.coerceIn(0.01f, 0.99f).let { it / (1 - it) }
    val both = odds(first) * odds(second)
    return both / (1 + both)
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

/** Hands and hair often reach further than the model says, and legs most of all. */
private fun Box.withMargin() = Box(
    score, left - width * MARGIN, top - height * MARGIN, right + width * MARGIN, bottom + height * MARGIN_BELOW
)

private infix fun Box.and(other: Box) = Box(
    max(score, other.score),
    min(left, other.left), min(top, other.top), max(right, other.right), max(bottom, other.bottom)
)

private fun Box.within(area: Box): Box? = Box(
    score,
    max(left, area.left), max(top, area.top), min(right, area.right), min(bottom, area.bottom)
).takeIf { it.width > 0 && it.height > 0 }

/** A face this clear is somebody, whatever the rest looks like. */
private const val CLEAR_FACE = 0.9f
private const val MARGIN = 0.1f
private const val MARGIN_BELOW = 0.2f
private const val SAME = 0.5f
private const val INSIDE = 0.85f
