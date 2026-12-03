package com.example.planoobra.data.sync

/**
 * Identificadores das entidades persistidas localmente e sincronizadas com a API REST.
 */
enum class SyncEntityType(val wireName: String) {
    OBRA("OBRA"),
    FUNCIONARIO("FUNCIONARIO"),
    MATERIAL("MATERIAL"),
    MOVIMENTACAO_ESTOQUE("MOVIMENTACAO_ESTOQUE"),
    TAREFA("TAREFA"),
    OCORRENCIA("OCORRENCIA"),
    HISTORICO_EVENTO("HISTORICO_EVENTO")
}

/**
 * Tipos de mutação suportados na fila de sincronização (Outbox).
 */
enum class SyncOperationType(val wireName: String) {
    UPSERT("UPSERT"),
    DELETE("DELETE")
}

/**
 * Estado atual do motor de sincronização Offline-First.
 */
sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data class Synced(val timestamp: Long) : SyncStatus
    data class Error(val message: String, val pendingCount: Int) : SyncStatus
}

/**
 * Estado observável pela UI para exibir indicadores de modo offline, pendências e sincronização.
 */
data class SyncUiState(
    val isOnline: Boolean = false,
    val isApiConfigured: Boolean = false,
    val pendingCount: Int = 0,
    val status: SyncStatus = SyncStatus.Idle
)
