package com.easytecno0719.app.domain.sync

import com.easytecno0719.app.core.AppResult
import kotlinx.coroutines.flow.StateFlow

/**
 * Motor de descarga (Pull): trae el catálogo completo (productos, precios, series,
 * clientes, usuarios) desde FileMaker Data API y puebla la base de datos local.
 * Pensado para ejecutarse en segundo plano (worker/timer) y también manualmente
 * (botón "Sincronizar" en la UI).
 */
interface CatalogSyncEngine {
    val state: StateFlow<SyncEngineState>
    suspend fun syncCatalog(): AppResult<SyncSummary>
}

/**
 * Motor de subida (Push): busca ventas locales en estado PENDING/FAILED, construye
 * el payload JSON de FileMaker Data API y las envía. Maneja reintentos con backoff.
 */
interface SalesSyncEngine {
    val state: StateFlow<SyncEngineState>
    suspend fun syncPendingSales(): AppResult<SyncSummary>
}

/** Orquestador de alto nivel usado por la UI / WorkManager / scheduler de escritorio. */
interface SyncManager {
    val catalogState: StateFlow<SyncEngineState>
    val salesState: StateFlow<SyncEngineState>
    suspend fun syncAll(): AppResult<Unit>
    suspend fun syncCatalogOnly(): AppResult<SyncSummary>
    suspend fun syncPendingSalesOnly(): AppResult<SyncSummary>
}
