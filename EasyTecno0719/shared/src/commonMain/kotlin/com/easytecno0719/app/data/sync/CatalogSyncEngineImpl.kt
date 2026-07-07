package com.easytecno0719.app.data.sync

import com.easytecno0719.app.core.AppFailure
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.core.time.currentTimeMillis
import com.easytecno0719.app.data.local.datasource.AppUserLocalDataSource
import com.easytecno0719.app.data.local.datasource.ClientLocalDataSource
import com.easytecno0719.app.data.local.datasource.SyncLogLocalDataSource
import com.easytecno0719.app.data.remote.filemaker.FileMakerDataApiClient
import com.easytecno0719.app.data.remote.filemaker.FileMakerLayouts
import com.easytecno0719.app.data.remote.filemaker.mapper.toClient
import com.easytecno0719.app.data.remote.filemaker.mapper.toClientFromInvoice
import com.easytecno0719.app.data.remote.filemaker.mapper.toPriceList
import com.easytecno0719.app.data.remote.filemaker.mapper.toProduct
import com.easytecno0719.app.data.remote.filemaker.mapper.toSeriesLot
import com.easytecno0719.app.data.remote.filemaker.mapper.toUserTriple
import com.easytecno0719.app.core.security.PasswordHasher
import com.easytecno0719.app.domain.repository.ProductRepository
import com.easytecno0719.app.domain.sync.CatalogSyncEngine
import com.easytecno0719.app.domain.sync.SyncEngineState
import com.easytecno0719.app.domain.sync.SyncSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Motor de descarga (Pull). Trae Productos, Precios, Series, Clientes (Api Clientes,
 * con respaldo derivado de Facturas si esa presentación aún no existe) y Usuarios
 * desde FileMaker Data API y reemplaza el catálogo local en
 * transacciones atómicas por tabla. Pensado para ejecutarse:
 *  - Al primer arranque de la app (tras login).
 *  - Periódicamente en segundo plano (WorkManager en Android / scheduler en Desktop).
 *  - Manualmente desde un botón "Sincronizar catálogo".
 */
class CatalogSyncEngineImpl(
    private val salesApiClient: FileMakerDataApiClient,
    private val productRepository: ProductRepository,
    private val clientLocal: ClientLocalDataSource,
    private val userLocal: AppUserLocalDataSource,
    private val syncLog: SyncLogLocalDataSource,
) : CatalogSyncEngine {

    private val _state = MutableStateFlow<SyncEngineState>(SyncEngineState.Idle)
    override val state: StateFlow<SyncEngineState> = _state.asStateFlow()

    override suspend fun syncCatalog(): AppResult<SyncSummary> {
        val startedAt = currentTimeMillis()
        return try {
            doSyncCatalog(startedAt)
        } catch (t: Throwable) {
            // Cualquier excepción no prevista (parseo JSON inesperado, IO, etc.) se
            // convierte en un error visible en la UI en vez de perderse silenciosamente.
            fail(startedAt, AppFailure.Unknown(t))
        }
    }

    private suspend fun doSyncCatalog(startedAt: Long): AppResult<SyncSummary> {
        _state.value = SyncEngineState.Running("Descargando productos...")

        val productsResult = salesApiClient.getAllRecords(FileMakerLayouts.PRODUCTOS)
        if (productsResult is AppResult.Error) return fail(startedAt, productsResult.failure)
        val products = (productsResult as AppResult.Success).data.map { it.toProduct() }
        if (products.isEmpty()) {
            return fail(
                startedAt,
                AppFailure.NotFound(
                    "FileMaker no devolvió ningún producto desde la presentación '${FileMakerLayouts.PRODUCTOS}'. " +
                        "Verifica que el usuario tenga acceso a esa presentación y que existan registros.",
                ),
            )
        }

        _state.value = SyncEngineState.Running("Descargando precios...")
        val pricesResult = salesApiClient.getAllRecords(FileMakerLayouts.PRECIOS_PRODUCTO)
        if (pricesResult is AppResult.Error) return fail(startedAt, pricesResult.failure)
        val prices = (pricesResult as AppResult.Success).data.map { it.toPriceList() }

        _state.value = SyncEngineState.Running("Descargando números de serie...")
        val seriesResult = salesApiClient.getAllRecords(FileMakerLayouts.SERIES)
        if (seriesResult is AppResult.Error) return fail(startedAt, seriesResult.failure)
        val series = (seriesResult as AppResult.Success).data.map { it.toSeriesLot() }

        val saveCatalogResult = productRepository.replaceCatalog(products, prices, series)
        if (saveCatalogResult is AppResult.Error) return fail(startedAt, saveCatalogResult.failure)

        _state.value = SyncEngineState.Running("Descargando clientes...")
        val clientsResult = salesApiClient.getAllRecords(FileMakerLayouts.CLIENTES)
        when (clientsResult) {
            is AppResult.Success -> {
                val clients = clientsResult.data.map { it.toClient() }.filter { it.idCliente.isNotBlank() }
                clientLocal.replaceCatalog(clients)
            }
            is AppResult.Error -> {
                // Respaldo: si "Api Clientes" todavía no existe/está accesible, se derivan
                // clientes mínimos (solo id + nombre) desde las facturas ya sincronizadas.
                val invoicesResult = salesApiClient.getAllRecords(FileMakerLayouts.FACTURAS)
                if (invoicesResult is AppResult.Success) {
                    val clients = invoicesResult.data.map { it.toClientFromInvoice() }
                        .filter { it.idCliente.isNotBlank() }
                        .distinctBy { it.idCliente }
                    clientLocal.replaceCatalog(clients)
                }
            }
        }
        // Nota: si la descarga de clientes falla no se aborta todo el pull; los clientes
        // seguirán resolviéndose "al vuelo" al facturar (ver ClientRepository.upsertLocal).

        _state.value = SyncEngineState.Running("Descargando usuarios...")
        val usersResult = salesApiClient.getAllRecords(FileMakerLayouts.USUARIOS)
        if (usersResult is AppResult.Success) {
            val hashedUsers = usersResult.data.map { it.toUserTriple() }
                .filter { (usuario, _, _) -> usuario.isNotBlank() }
                .map { (usuario, contrasena, tipo) -> Triple(usuario, PasswordHasher.hash(usuario, contrasena), tipo) }
            userLocal.replaceCatalog(hashedUsers)
        }

        val finishedAt = currentTimeMillis()
        val summary = SyncSummary(
            itemsProcessed = products.size + prices.size + series.size,
            itemsFailed = 0,
            durationMillis = finishedAt - startedAt,
        )
        syncLog.record("PULL_CATALOG", startedAt, finishedAt, success = true, itemsProcessed = summary.itemsProcessed, errorMessage = null)
        _state.value = SyncEngineState.Success(summary)
        return AppResult.Success(summary)
    }

    private suspend fun fail(startedAt: Long, failure: AppFailure): AppResult<SyncSummary> {
        val finishedAt = currentTimeMillis()
        syncLog.record("PULL_CATALOG", startedAt, finishedAt, success = false, itemsProcessed = 0, errorMessage = failure.message)
        _state.value = SyncEngineState.Failed(failure.message)
        return AppResult.Error(failure)
    }
}
