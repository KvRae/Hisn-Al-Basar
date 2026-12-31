package com.kvrae.hisn.domain.detection

/**
 * [worst] is what the quick model found most suspicious. [opinion] is how sure the second model is
 * that something sexual is shown, or 0 if there was nothing to ask about.
 */
data class ScanResult(
    val blocked: Boolean,
    val worst: Scores,
    val opinion: Float,
    val regionsScanned: Int,
    val inferenceMs: Long,
)
