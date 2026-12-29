package com.kvrae.hisn.data.detection

import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import com.google.ai.edge.litert.Environment

/**
 * What the models run on. It is part of the app: the one in Google Play services would tell Google who
 * uses Hisn, and isn't on every phone. One per process; it stays open.
 */
object ModelRuntime {
    val environment: Environment by lazy { Environment.create() }

    /**
     * Two cores are almost as quick as four at finding people on a Redmi 13C, and quicker than its GPU. With
     * four, the open app no longer scrolled smoothly.
     */
    fun options() = CompiledModel.Options(Accelerator.CPU).apply {
        cpuOptions = CompiledModel.CpuOptions(numThreads = 2)
    }
}
