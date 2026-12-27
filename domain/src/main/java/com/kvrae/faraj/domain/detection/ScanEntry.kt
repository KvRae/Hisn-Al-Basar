package com.kvrae.faraj.domain.detection

data class ScanEntry(val id: Long, val app: String, val captureMs: Long, val result: ScanResult)
