package com.kvrae.faraj.data.detection

import android.content.Context
import android.graphics.Bitmap
import com.google.ai.edge.litert.Environment
import com.kvrae.faraj.domain.detection.Region
import com.kvrae.faraj.domain.detection.peopleFrom

/** Finds the people on the screen. The models load when they are first needed. Not thread safe. */
class PeopleFinder(context: Context, environment: Environment) : AutoCloseable {
    private val faces = FaceFinder(context, environment)
    private val bodies = lazy { BodyFinder(context, environment) }

    /** The areas of [bitmap], a software bitmap, that show a person. */
    fun find(bitmap: Bitmap): List<Region> =
        peopleFrom(faces.find(bitmap), bodies.value.find(bitmap))
            .mapNotNull { it.regionIn(bitmap.width, bitmap.height) }
            .distinct()

    override fun close() {
        faces.close()
        if (bodies.isInitialized()) bodies.value.close()
    }
}
