package com.easytecno0719.app.data.repository

import com.easytecno0719.app.core.AppFailure
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.data.local.datasource.ProductLocalDataSource
import com.easytecno0719.app.data.remote.filemaker.ProductRemoteDataSource
import com.easytecno0719.app.domain.model.PriceList
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.model.SeriesLot
import com.easytecno0719.app.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow

class ProductRepositoryImpl(
    private val local: ProductLocalDataSource,
    private val remote: ProductRemoteDataSource,
) : ProductRepository {

    override fun observeAll(): Flow<List<Product>> = local.observeAll()

    override suspend fun search(query: String, limit: Int): List<Product> = local.search(query, limit)

    override suspend fun findByBarcode(barcode: String): Product? = local.findByBarcode(barcode)

    override suspend fun getById(ccProducto: String): Product? = local.getById(ccProducto)

    override suspend fun getPriceList(ccProducto: String, nPrecio: String): PriceList? =
        local.getPriceList(ccProducto, nPrecio)

    override suspend fun getPriceLists(ccProducto: String): List<PriceList> =
        local.getPriceLists(ccProducto)

    override suspend fun getAvailableSeries(ccProducto: String): List<SeriesLot> =
        local.getAvailableSeries(ccProducto)

    override suspend fun searchAvailableSeries(query: String, limit: Int): List<SeriesLot> =
        local.searchAvailableSeries(query, limit)

    override suspend fun replaceCatalog(
        products: List<Product>,
        priceLists: List<PriceList>,
        series: List<SeriesLot>,
    ): AppResult<Unit> = try {
        local.replaceCatalog(products, priceLists, series)
        AppResult.Success(Unit)
    } catch (t: Throwable) {
        AppResult.Error(AppFailure.Database("No se pudo guardar el catálogo local", t))
    }

    override suspend fun fetchRemoteStock(ccProducto: String): AppResult<Double> =
        remote.fetchStock(ccProducto)

    override suspend fun updateLocalStock(ccProducto: String, existencias: Double) =
        local.updateStock(ccProducto, existencias)
}
