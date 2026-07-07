package com.easytecno0719.app.domain.repository

import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.model.PriceList
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.model.SeriesLot
import kotlinx.coroutines.flow.Flow

/**
 * Toda lectura se resuelve exclusivamente contra la base de datos local (offline-first).
 * Las únicas excepciones que tocan la red son el [com.easytecno0719.app.domain.sync.CatalogSyncEngine]
 * (sincronización en bloque) y [fetchRemoteStock] (validación puntual de existencias
 * "justo a tiempo" al confirmar una venta; ver [com.easytecno0719.app.domain.usecase.ValidateStockUseCase]).
 */
interface ProductRepository {
    fun observeAll(): Flow<List<Product>>
    suspend fun search(query: String, limit: Int = 50): List<Product>
    suspend fun findByBarcode(barcode: String): Product?
    suspend fun getById(ccProducto: String): Product?
    suspend fun getPriceList(ccProducto: String, nPrecio: String = "1"): PriceList?
    suspend fun getPriceLists(ccProducto: String): List<PriceList>
    suspend fun getAvailableSeries(ccProducto: String): List<SeriesLot>
    suspend fun searchAvailableSeries(query: String, limit: Int = 30): List<SeriesLot>
    suspend fun replaceCatalog(
        products: List<Product>,
        priceLists: List<PriceList>,
        series: List<SeriesLot>,
    ): AppResult<Unit>

    /** Consulta el stock REAL de un solo producto directamente en FileMaker (sin caché). */
    suspend fun fetchRemoteStock(ccProducto: String): AppResult<Double>

    /** Corrige la existencia cacheada localmente con el valor real recibido del servidor. */
    suspend fun updateLocalStock(ccProducto: String, existencias: Double)
}
