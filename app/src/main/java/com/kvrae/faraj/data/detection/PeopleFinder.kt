package com.kvrae.faraj.data.detection

import android.content.Context
import android.graphics.Bitmap
import com.google.ai.edge.litert.Environment
import com.kvrae.faraj.domain.detection.BlurTarget
import com.kvrae.faraj.domain.detection.Region
import com.kvrae.faraj.domain.detection.peopleFrom

/** Finds the people to blur. The models load when they are first needed. Not thread safe. */
class PeopleFinder(context: Context, environment: Environment) : AutoCloseable {
    private val faces = FaceFinder(context, environment)
    private val bodies = lazy { BodyFinder(context, environment) }
    private val gender = lazy { GenderClassifier(context, environment) }

    /** The areas of [bitmap], a software bitmap, that show someone [target] includes. */
    fun find(bitmap: Bitmap, target: BlurTarget): List<Region> =
        peopleFrom(faces.find(bitmap), bodies.value.find(bitmap)) { face ->
            if (target == BlurTarget.EVERYONE) null else gender.value.womanAt(bitmap, face)
        }
            .filter(target::includes)
            .mapNotNull { it.area.regionIn(bitmap.width, bitmap.height) }
            .distinct()

    override fun close() {
        faces.close()
        for (model in listOf(bodies, gender)) if (model.isInitialized()) model.value.close()
    }
}
