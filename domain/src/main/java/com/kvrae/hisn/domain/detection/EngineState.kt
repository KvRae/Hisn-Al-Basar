package com.kvrae.hisn.domain.detection

/** Whether the detection model can be used yet. */
sealed interface EngineState {
    data object Idle : EngineState
    data object Loading : EngineState
    data object Ready : EngineState
    data class Failed(val message: String) : EngineState
}
