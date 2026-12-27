package com.kvrae.faraj.data.detection

import com.kvrae.faraj.domain.detection.ScanResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ScanEntry(val id: Long, val app: String, val captureMs: Long, val result: ScanResult)

/** Recent scores and timings for tuning. Held in memory only, and never contains images. */
object ScanLog {
    private const val MAX = 50
    private val _entries = MutableStateFlow<List<ScanEntry>>(emptyList())
    val entries: StateFlow<List<ScanEntry>> = _entries.asStateFlow()

    fun add(app: String, captureMs: Long, result: ScanResult) = _entries.update { old ->
        val id = (old.firstOrNull()?.id ?: 0) + 1
        (listOf(ScanEntry(id, app, captureMs, result)) + old).take(MAX)
    }
}
