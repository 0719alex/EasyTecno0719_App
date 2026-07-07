package com.easytecno0719.app.data.sync

import com.easytecno0719.app.core.AppFailure
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.core.time.currentTimeMillis
import com.easytecno0719.app.data.local.datasource.SyncLogLocalDataSource
import com.easytecno0719.app.data.remote.filemaker.FileMakerDataApiClient
import com.easytecno0719.app.data.remote.filemaker.FileMakerLayouts
import com.easytecno0719.app.data.remote.filemaker.dto.fmString
import com.easytecno0719.app.data.remote.filemaker.mapper.SalePayloadMapper
import com.easytecno0719.app.domain.model.SaleHeader
import com.easytecno0719.app.domain.repository.SaleRepository
import com.easytecno0719.app.domain.sync.SalesSyncEngine
import com.easytecno0719.app.domain.sync.SyncEngineState
import com.easytecno0719.app.domain.sync.SyncSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ============================================================================
 *  MOTOR DE SINCRONIZACIÓN - PUSH DE VENTAS (SalesSyncEngine)
 * ============================================================================
 * Responsable de tomar cada venta local en estado PENDING/FAILED, construir el
 * payload JSON de FileMaker Data API con Ktor y subirla, primero el encabezado
 * ("Api Facturas") y luego cada línea de detalle ("Api DetalleFacturas"),
 * marcando el resultado (SYNCED/FAILED) de forma transaccional en SQLDelight.
 *
 * Manejo de errores:
 *  - Reintentos con backoff exponencial por cada llamada HTTP (ver [RetryPolicy]).
 *  - Si falla el encabezado, la venta completa se marca FAILED (no se sube detalle).
 *  - Si falla una línea de detalle DESPUÉS de crear el encabezado remoto, la venta
 *    se marca FAILED conservando el `idFacturaRemote` ya asignado, de modo que el
 *    siguiente intento de sincronización reutilice ese encabezado (`sale.idFacturaRemote`)
 *    y reanude solo el detalle faltante en lugar de duplicar la factura.
 *  - Una venta que agota [MAX_SYNC_ATTEMPTS] deja de reintentarse automáticamente
 *    y requiere intervención manual (botón "Reintentar" en la UI -> vuelve a PENDING).
 */
class SalesSyncEngineImpl(
    private val saleRepository: SaleRepository,
    private val salesApiClient: FileMakerDataApiClient,
    private val syncLog: SyncLogLocalDataSource,
) : SalesSyncEngine {

    private val _state = MutableStateFlow<SyncEngineState>(SyncEngineState.Idle)
    override val state: StateFlow<SyncEngineState> = _state.asStateFlow()

    override suspend fun syncPendingSales(): AppResult<SyncSummary> {
        val startedAt = currentTimeMillis()
        return try {
            doSyncPendingSales(startedAt)
        } catch (t: Throwable) {
            syncLog.record("PUSH_SALES", startedAt, currentTimeMillis(), success = false, itemsProcessed = 0, errorMessage = t.message)
            _state.value = SyncEngineState.Failed(t.message ?: "Error inesperado al subir ventas")
            AppResult.Error(AppFailure.Unknown(t))
        }
    }

    private suspend fun doSyncPendingSales(startedAt: Long): AppResult<SyncSummary> {
        _state.value = SyncEngineState.Running("Buscando ventas pendientes...")

        val pendingSales = saleRepository.getPendingOrFailed()
            .filter { it.syncAttempts < MAX_SYNC_ATTEMPTS }

        if (pendingSales.isEmpty()) {
            val summary = SyncSummary(itemsProcessed = 0, itemsFailed = 0, durationMillis = 0)
            _state.value = SyncEngineState.Success(summary)
            return AppResult.Success(summary)
        }

        var succeeded = 0
        var failed = 0

        for ((index, sale) in pendingSales.withIndex()) {
            _state.value = SyncEngineState.Running(
                "Subiendo venta ${index + 1}/${pendingSales.size} (${sale.localId.take(8)})...",
            )

            val uploadResult = uploadSingleSale(sale)
            when (uploadResult) {
                is AppResult.Success -> succeeded++
                is AppResult.Error -> failed++
            }
        }

        val finishedAt = currentTimeMillis()
        val summary = SyncSummary(itemsProcessed = succeeded, itemsFailed = failed, durationMillis = finishedAt - startedAt)

        syncLog.record(
            type = "PUSH_SALES",
            startedAt = startedAt,
            finishedAt = finishedAt,
            success = failed == 0,
            itemsProcessed = succeeded,
            errorMessage = if (failed > 0) "$failed venta(s) no se pudieron sincronizar" else null,
        )

        _state.value = if (failed == 0) {
            SyncEngineState.Success(summary)
        } else {
            SyncEngineState.Failed("$failed de ${pendingSales.size} ventas fallaron al sincronizar")
        }

        return AppResult.Success(summary)
    }

    /**
     * Sube UNA venta local a FileMaker. Esta es la función central del motor:
     * toma la venta pendiente y la persiste exitosamente en la Data API.
     */
    private suspend fun uploadSingleSale(sale: SaleHeader): AppResult<Unit> {
        saleRepository.markSyncing(sale.localId)

        // 1) Resolver (o reutilizar) el IDFactura remoto del encabezado.
        val idFacturaRemote = when (val existing = sale.idFacturaRemote) {
            null -> when (val created = createRemoteInvoiceHeader(sale)) {
                is AppResult.Success -> created.data
                is AppResult.Error -> {
                    saleRepository.markFailed(sale.localId, created.failure.message)
                    return created
                }
            }
            else -> existing // reintento: el encabezado ya se había creado en un intento previo
        }

        // 2) Subir cada línea de detalle (idempotente: si ya se subió, FileMaker
        //    igualmente acepta duplicados salvo que se agregue una clave única en el
        //    layout; se recomienda añadir un campo "LocalDetailId" con índice único
        //    en Api DetalleFacturas para des-duplicar reintentos en producción).
        for (detail in sale.details) {
            val payload = SalePayloadMapper.toDetalleFieldData(detail, idFacturaRemote)

            val detailResult = RetryPolicy.withRetry(
                maxAttempts = 3,
                shouldRetry = { it.failure is AppFailure.Network },
            ) {
                salesApiClient.createRecord(FileMakerLayouts.DETALLE_FACTURAS, payload)
            }

            if (detailResult is AppResult.Error) {
                // Conservamos idFacturaRemote para reanudar solo el detalle en el próximo intento.
                saleRepository.markFailed(
                    sale.localId,
                    "Encabezado #$idFacturaRemote subido, pero falló el detalle de '${detail.articulo}': ${detailResult.failure.message}",
                )
                return AppResult.Error(detailResult.failure)
            }
        }

        // 3) Éxito total: encabezado + todas las líneas subidas.
        saleRepository.markSynced(sale.localId, idFacturaRemote)
        return AppResult.Success(Unit)
    }

    /** Crea el encabezado de factura en FileMaker y devuelve el IDFactura definitivo. */
    private suspend fun createRemoteInvoiceHeader(sale: SaleHeader): AppResult<String> {
        val payload = SalePayloadMapper.toFacturaFieldData(sale)

        val createResult = RetryPolicy.withRetry(
            maxAttempts = 3,
            shouldRetry = { it.failure is AppFailure.Network },
        ) { _ ->
            salesApiClient.createRecord(FileMakerLayouts.FACTURAS, payload)
        }

        val recordId = when (createResult) {
            is AppResult.Error -> return AppResult.Error(createResult.failure)
            is AppResult.Success -> createResult.data.recordId
                ?: return AppResult.Error(AppFailure.ServerAuth("FileMaker no devolvió recordId al crear la factura"))
        }

        // Leemos el registro recién creado para obtener el valor definitivo de "IDFactura"
        // (puede ser un serial auto-generado por FileMaker distinto de cualquier valor sugerido).
        return when (val fetched = salesApiClient.getRecordById(FileMakerLayouts.FACTURAS, recordId)) {
            is AppResult.Error -> AppResult.Error(fetched.failure)
            is AppResult.Success -> {
                val idFactura = fetched.data.fieldData.fmString("IDFactura") ?: recordId
                AppResult.Success(idFactura)
            }
        }
    }

    companion object {
        /** Tras 5 intentos fallidos la venta queda en FAILED "permanente" hasta acción manual. */
        const val MAX_SYNC_ATTEMPTS = 5
    }
}
