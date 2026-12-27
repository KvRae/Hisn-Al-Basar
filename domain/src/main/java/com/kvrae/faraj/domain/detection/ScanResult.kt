package com.kvrae.faraj.domain.detection

/** [worst] is the most suspicious region that was scanned. */
data class ScanResult(
    val blocked: Boolean,
    val worst: Scores,
    val regionsScanned: Int,
    val inferenceMs: Long,
)
