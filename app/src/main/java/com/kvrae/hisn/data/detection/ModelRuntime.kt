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
     * Half of the cores, so that the open app keeps the others. On a Redmi 13C, four cores find people in half
     * the time that the GPU needs, and the GPU stays free for scrolling.
     */
    fun options() = CompiledModel.Options(Accelerator.CPU).apply {
        val cores = Runtime.getRuntime().availableProcessors() / 2
        cpuOptions = CompiledModel.CpuOptions(numThreads = cores.coerceIn(1, MAX_CORES))
    }

    private const val MAX_CORES = 4
}
