package com.easytecno0719.app.data.sync

import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.sync.CatalogSyncEngine
import com.easytecno0719.app.domain.sync.SalesSyncEngine
import com.easytecno0719.app.domain.sync.SyncEngineState
import com.easytecno0719.app.domain.sync.SyncManager
import com.easytecno0719.app.domain.sync.SyncSummary
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Orquestador de alto nivel expuesto a la capa de presentación y a los workers en
 * segundo plano (Android `WorkManager`, Desktop `ScheduledExecutorService`).
 * Garantiza, vía [Mutex], que no se ejecuten dos sincronizaciones en paralelo
 * (evita condiciones de carrera sobre la base de datos local y sobre el token FM).
 */
class SyncManagerImpl(
    private val catalogSyncEngine: CatalogSyncEngine,
    private val salesSyncEngine: SalesSyncEngine,
) : SyncManager {

    private val syncMutex = Mutex()

    override val catalogState: StateFlow<SyncEngineState> = catalogSyncEngine.state
    override val salesState: StateFlow<SyncEngineState> = salesSyncEngine.state

    override suspend fun syncAll(): AppResult<Unit> = syncMutex.withLock {
        // Primero se sube lo pendiente (para no perder ventas si el catálogo tarda o falla)
        // y luego se refresca el catálogo (precios/existencias más recientes).
        val pushResult = salesSyncEngine.syncPendingSales()
        if (pushResult is AppResult.Error) return@withLock AppResult.Error(pushResult.failure)

        val pullResult = catalogSyncEngine.syncCatalog()
        if (pullResult is AppResult.Error) return@withLock AppResult.Error(pullResult.failure)

        AppResult.Success(Unit)
    }

    override suspend fun syncCatalogOnly(): AppResult<SyncSummary> = syncMutex.withLock {
        catalogSyncEngine.syncCatalog()
    }

    override suspend fun syncPendingSalesOnly(): AppResult<SyncSummary> = syncMutex.withLock {
        salesSyncEngine.syncPendingSales()
    }
}
