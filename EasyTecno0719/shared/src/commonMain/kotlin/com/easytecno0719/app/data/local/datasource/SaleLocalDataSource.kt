package com.easytecno0719.app.data.local.datasource

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrDefault
import com.easytecno0719.app.core.time.currentTimeMillis
import com.easytecno0719.app.data.local.mapper.toDomain
import com.easytecno0719.app.database.AppDatabase
import com.easytecno0719.app.domain.model.PreparedSale
import com.easytecno0719.app.domain.model.SaleHeader
import com.benasher44.uuid.uuid4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SaleLocalDataSource(
    private val db: AppDatabase,
) {
    private val ioDispatcher = Dispatchers.IO

    fun observeSales(): Flow<List<SaleHeader>> =
        db.saleHeaderQueries.selectAllOrderedByDate().asFlow().mapToList(ioDispatcher).map { headers ->
            headers.map { header -> header.toDomain(detailsFor(header.localId)) }
        }

    fun observePendingCount(): Flow<Long> =
        db.saleHeaderQueries.countPending().asFlow().mapToOneOrDefault(0L, ioDispatcher)

    suspend fun getPendingOrFailed(): List<SaleHeader> = withContext(ioDispatcher) {
        db.saleHeaderQueries.selectPending().executeAsList().map { it.toDomain(detailsFor(it.localId)) }
    }

    suspend fun getByLocalId(localId: String): SaleHeader? = withContext(ioDispatcher) {
        db.saleHeaderQueries.selectByLocalId(localId).executeAsOneOrNull()?.toDomain(detailsFor(localId))
    }

    private fun detailsFor(headerLocalId: String) =
        db.saleDetailQueries.selectByHeader(headerLocalId).executeAsList().map { it.toDomain() }

    /** Inserta encabezado + líneas en una única transacción ACID con estado inicial PENDING. */
    suspend fun insertSale(prepared: PreparedSale): SaleHeader = withContext(ioDispatcher) {
        val now = currentTimeMillis()
        val headerId = uuid4().toString()

        db.transaction {
            db.saleHeaderQueries.insert(
                localId = headerId,
                idFacturaRemote = null,
                idCliente = prepared.idCliente,
                nombreCliente = prepared.nombreCliente,
                tipo = prepared.tipo.label,
                vendedor = prepared.vendedor,
                cajero = prepared.cajero,
                metodoPago = prepared.metodoPago.label,
                fechaCobro = prepared.fechaCobroEpochMillis,
                subtotal = prepared.subtotal,
                impuestos = prepared.impuestos,
                total = prepared.total,
                syncStatus = "PENDING",
                syncAttempts = 0,
                syncError = null,
                createdAt = now,
                updatedAt = now,
            )

            prepared.lines.forEach { line ->
                db.saleDetailQueries.insert(
                    localId = uuid4().toString(),
                    saleHeaderLocalId = headerId,
                    ccProducto = line.ccProducto,
                    codigoBarra = line.codigoBarra,
                    articulo = line.articulo,
                    nPrecio = line.nPrecio,
                    descuentoProducto = line.descuentoProducto,
                    exentoGrabado = line.exentoGrabado,
                    imeiSerie = line.imeiSerie,
                    seleccionPrecio = line.seleccionPrecio.toLabel(),
                    precioUnidad = line.precioUnidad,
                    cantidad = line.cantidad,
                    undFac = line.undFac,
                    totalLinea = line.totalLinea,
                )

                // Si la línea lleva serie/IMEI, se marca como VENDIDO para no volver a ofrecerla.
                line.imeiSerie?.let { serie ->
                    db.seriesLotQueries.markAsUsed(line.ccProducto, serie)
                }
            }
        }

        db.saleHeaderQueries.selectByLocalId(headerId).executeAsOne().toDomain(detailsFor(headerId))
    }

    suspend fun markSyncing(localId: String) {
        withContext(ioDispatcher) {
            db.saleHeaderQueries.markSyncing(currentTimeMillis(), localId)
        }
    }

    suspend fun markSynced(localId: String, idFacturaRemote: String) {
        withContext(ioDispatcher) {
            db.saleHeaderQueries.markSynced(idFacturaRemote, currentTimeMillis(), localId)
        }
    }

    suspend fun markFailed(localId: String, errorMessage: String) {
        withContext(ioDispatcher) {
            db.saleHeaderQueries.markFailed(errorMessage, currentTimeMillis(), localId)
        }
    }

    suspend fun resetToPending(localId: String) {
        withContext(ioDispatcher) {
            db.saleHeaderQueries.resetToPending(currentTimeMillis(), localId)
        }
    }
}
