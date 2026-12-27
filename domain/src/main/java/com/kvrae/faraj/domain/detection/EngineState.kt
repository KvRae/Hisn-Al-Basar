package com.kvrae.faraj.domain.detection

/** Whether the detection model can be used yet. */
sealed interface EngineState {
    data object Idle : EngineState
    data object Loading : EngineState
    data class Ready(val accelerator: String) : EngineState
    data class Failed(val message: String) : EngineState
}
