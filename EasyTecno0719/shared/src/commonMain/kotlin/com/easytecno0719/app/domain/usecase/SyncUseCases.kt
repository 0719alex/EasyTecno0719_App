package com.easytecno0719.app.domain.usecase

import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.repository.SaleRepository
import com.easytecno0719.app.domain.sync.SyncManager
import com.easytecno0719.app.domain.sync.SyncSummary
import kotlinx.coroutines.flow.Flow

class SyncCatalogUseCase(
    private val syncManager: SyncManager,
) {
    suspend operator fun invoke(): AppResult<SyncSummary> = syncManager.syncCatalogOnly()
}

class SyncPendingSalesUseCase(
    private val syncManager: SyncManager,
) {
    suspend operator fun invoke(): AppResult<SyncSummary> = syncManager.syncPendingSalesOnly()
}

class ObservePendingSalesCountUseCase(
    private val saleRepository: SaleRepository,
) {
    operator fun invoke(): Flow<Long> = saleRepository.observePendingCount()
}
