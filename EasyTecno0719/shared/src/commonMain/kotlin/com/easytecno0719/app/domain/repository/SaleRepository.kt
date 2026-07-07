package com.easytecno0719.app.domain.repository

import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.model.PreparedSale
import com.easytecno0719.app.domain.model.SaleHeader
import com.easytecno0719.app.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

interface SaleRepository {
    fun observeSales(): Flow<List<SaleHeader>>
    fun observePendingCount(): Flow<Long>
    suspend fun getPendingOrFailed(): List<SaleHeader>
    suspend fun getByLocalId(localId: String): SaleHeader?

    /** Inserta encabezado + detalle en una única transacción local con estado PENDING. */
    suspend fun createSale(prepared: PreparedSale): AppResult<SaleHeader>

    suspend fun markSyncing(localId: String)
    suspend fun markSynced(localId: String, idFacturaRemote: String)
    suspend fun markFailed(localId: String, errorMessage: String)
    suspend fun updateStatus(localId: String, status: SyncStatus)
}
