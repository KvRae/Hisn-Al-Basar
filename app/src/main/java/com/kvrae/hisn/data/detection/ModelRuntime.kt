package com.kvrae.hisn.data.detection

import com.google.ai.edge.litert.Environment

/**
 * What the models run on. It is part of the app: the one in Google Play services would tell Google who
 * uses Hisn, and isn't on every phone. One per process; it stays open.
 */
object ModelRuntime {
    val environment: Environment by lazy { Environment.create() }
}
