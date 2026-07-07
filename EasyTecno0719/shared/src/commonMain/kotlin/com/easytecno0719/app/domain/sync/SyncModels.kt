package com.easytecno0719.app.domain.sync

/** Resultado agregado de una corrida de sincronización (pull o push). */
data class SyncSummary(
    val itemsProcessed: Int,
    val itemsFailed: Int,
    val durationMillis: Long,
)

/** Estado observable del motor de sincronización para reflejar en la UI (StateFlow). */
sealed class SyncEngineState {
    data object Idle : SyncEngineState()
    data class Running(val stage: String) : SyncEngineState()
    data class Success(val summary: SyncSummary) : SyncEngineState()
    data class Failed(val reason: String) : SyncEngineState()
}
