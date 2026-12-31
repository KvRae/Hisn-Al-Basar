package com.kvrae.hisn.data.detection

import android.content.Context
import android.graphics.Bitmap
import com.google.ai.edge.litert.Environment
import com.kvrae.hisn.domain.detection.BlurRule
import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.detection.Region
import com.kvrae.hisn.domain.detection.peopleFrom

/** Finds the people to blur. The models load when they are first needed. Not thread safe. */
class PeopleFinder(context: Context, environment: Environment) : AutoCloseable {
    private val faces = FaceFinder(context, environment)
    private val bodies = lazy { BodyFinder(context, environment) }
    private val gender = lazy { GenderClassifier(context, environment) }
    private val person = lazy { PersonClassifier(context, environment) }

    /** The areas of [bitmap], a software bitmap, that show someone [rule] includes. */
    fun find(bitmap: Bitmap, rule: BlurRule): List<Region> {
        val everyone = rule.target == BlurTarget.EVERYONE
        return peopleFrom(
            faces.find(bitmap), bodies.value.find(bitmap),
            faceOfWoman = { if (everyone) null else gender.value.womanAt(bitmap, it) },
            lookAt = { person.value.lookAt(bitmap, it) },
            tellApart = !everyone,
        )
            .filter(rule::includes)
            .mapNotNull { rule.areaOf(it).regionIn(bitmap.width, bitmap.height) }
            .distinct()
    }

    override fun close() {
        faces.close()
        for (model in listOf(bodies, gender, person)) if (model.isInitialized()) model.value.close()
    }
}
