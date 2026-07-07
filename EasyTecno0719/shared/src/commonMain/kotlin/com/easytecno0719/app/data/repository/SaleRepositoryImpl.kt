package com.easytecno0719.app.data.repository

import com.easytecno0719.app.core.AppFailure
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.data.local.datasource.SaleLocalDataSource
import com.easytecno0719.app.domain.model.PreparedSale
import com.easytecno0719.app.domain.model.SaleHeader
import com.easytecno0719.app.domain.model.SyncStatus
import com.easytecno0719.app.domain.repository.SaleRepository
import kotlinx.coroutines.flow.Flow

class SaleRepositoryImpl(
    private val local: SaleLocalDataSource,
) : SaleRepository {

    override fun observeSales(): Flow<List<SaleHeader>> = local.observeSales()

    override fun observePendingCount(): Flow<Long> = local.observePendingCount()

    override suspend fun getPendingOrFailed(): List<SaleHeader> = local.getPendingOrFailed()

    override suspend fun getByLocalId(localId: String): SaleHeader? = local.getByLocalId(localId)

    override suspend fun createSale(prepared: PreparedSale): AppResult<SaleHeader> = try {
        AppResult.Success(local.insertSale(prepared))
    } catch (t: Throwable) {
        AppResult.Error(AppFailure.Database("No se pudo guardar la venta localmente", t))
    }

    override suspend fun markSyncing(localId: String) = local.markSyncing(localId)

    override suspend fun markSynced(localId: String, idFacturaRemote: String) =
        local.markSynced(localId, idFacturaRemote)

    override suspend fun markFailed(localId: String, errorMessage: String) =
        local.markFailed(localId, errorMessage)

    override suspend fun updateStatus(localId: String, status: SyncStatus) {
        when (status) {
            SyncStatus.PENDING -> local.resetToPending(localId)
            SyncStatus.SYNCING -> local.markSyncing(localId)
            SyncStatus.SYNCED -> Unit // usar markSynced (requiere idFacturaRemote)
            SyncStatus.FAILED -> Unit // usar markFailed (requiere mensaje)
        }
    }
}
