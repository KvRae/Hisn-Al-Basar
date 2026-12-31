package com.kvrae.hisn.data.detection

import com.kvrae.hisn.domain.detection.Outcome
import com.kvrae.hisn.domain.detection.ScanEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** What Hisn did lately. Held in memory only, and never contains images. */
object ScanLog {
    private const val MAX = 50
    private val _entries = MutableStateFlow<List<ScanEntry>>(emptyList())
    val entries: StateFlow<List<ScanEntry>> = _entries.asStateFlow()

    fun add(app: String, outcome: Outcome) = _entries.update { old ->
        val id = (old.firstOrNull()?.id ?: 0) + 1
        (listOf(ScanEntry(id, app, System.currentTimeMillis(), outcome)) + old).take(MAX)
    }
}
