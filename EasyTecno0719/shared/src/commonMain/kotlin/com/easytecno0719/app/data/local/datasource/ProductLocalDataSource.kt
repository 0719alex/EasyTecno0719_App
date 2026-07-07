package com.easytecno0719.app.data.local.datasource

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.easytecno0719.app.core.time.currentTimeMillis
import com.easytecno0719.app.data.local.mapper.toDomain
import com.easytecno0719.app.database.AppDatabase
import com.easytecno0719.app.domain.model.PriceList
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.model.SeriesLot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Única puerta de acceso a las tablas de catálogo en SQLDelight. Todas las
 * lecturas de la UI pasan por aquí; nunca se consulta la red directamente.
 */
class ProductLocalDataSource(
    private val db: AppDatabase,
) {
    private val ioDispatcher = Dispatchers.IO

    fun observeAll(): Flow<List<Product>> =
        db.productQueries.selectAll().asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map { it.toDomain(barcodesFor(it.ccProducto)) }
        }

    suspend fun search(query: String, limit: Int): List<Product> = withContext(ioDispatcher) {
        db.productQueries.searchByText(query, limit.toLong()).executeAsList()
            .map { it.toDomain(barcodesFor(it.ccProducto)) }
    }

    suspend fun findByBarcode(barcode: String): Product? = withContext(ioDispatcher) {
        db.productQueries.findByBarcodeExact(barcode).executeAsOneOrNull()
            ?.let { it.toDomain(barcodesFor(it.ccProducto)) }
    }

    suspend fun getById(ccProducto: String): Product? = withContext(ioDispatcher) {
        db.productQueries.selectById(ccProducto).executeAsOneOrNull()
            ?.let { it.toDomain(barcodesFor(ccProducto)) }
    }

    private fun barcodesFor(ccProducto: String): List<String> =
        db.productBarcodeQueries.selectByProduct(ccProducto).executeAsList().map { it.codigoBarra }

    suspend fun getPriceList(ccProducto: String, nPrecio: String): PriceList? = withContext(ioDispatcher) {
        db.priceListQueries.selectByProductAndList(ccProducto, nPrecio).executeAsOneOrNull()?.toDomain()
    }

    /** Todas las listas de precio (NPrecio) disponibles para un producto. */
    suspend fun getPriceLists(ccProducto: String): List<PriceList> = withContext(ioDispatcher) {
        db.priceListQueries.selectByProduct(ccProducto).executeAsList().map { it.toDomain() }
    }

    /** Corrige la existencia cacheada localmente (usado tras validar contra el servidor). */
    suspend fun updateStock(ccProducto: String, existencias: Double) {
        withContext(ioDispatcher) {
            db.productQueries.updateStock(existencias, ccProducto)
        }
    }

    suspend fun getAvailableSeries(ccProducto: String): List<SeriesLot> = withContext(ioDispatcher) {
        db.seriesLotQueries.selectAvailableByProduct(ccProducto).executeAsList().map { it.toDomain() }
    }

    suspend fun searchAvailableSeries(query: String, limit: Int): List<SeriesLot> = withContext(ioDispatcher) {
        db.seriesLotQueries.searchAvailable(query, limit.toLong()).executeAsList().map { it.toDomain() }
    }

    /** Reemplaza todo el catálogo local dentro de una única transacción (usado por el Pull del SyncManager). */
    suspend fun replaceCatalog(
        products: List<Product>,
        priceLists: List<PriceList>,
        series: List<SeriesLot>,
    ) = withContext(ioDispatcher) {
        val now = currentTimeMillis()
        db.transaction {
            db.productBarcodeQueries.deleteAll()
            db.priceListQueries.deleteAll()
            db.seriesLotQueries.deleteAll()
            db.productQueries.deleteAll()

            products.forEach { product ->
                db.productQueries.upsert(
                    ccProducto = product.ccProducto,
                    articulo = product.articulo,
                    categoria = product.categoria,
                    imagenUrl = product.imagenUrl,
                    existencias = product.existencias,
                    descripcion1 = product.descripciones.descripcion1,
                    descripcion2 = product.descripciones.descripcion2,
                    descripcion3 = product.descripciones.descripcion3,
                    descripcion4 = product.descripciones.descripcion4,
                    estadoArticulo = product.estadoArticulo,
                    undXCaja = product.undXCaja,
                    undXPaq = product.undXPaq,
                    porcentajeIsv = product.porcentajeIsv,
                    lastSyncedAt = now,
                )
                product.barcodes.forEach { barcode ->
                    db.productBarcodeQueries.insertBarcode(product.ccProducto, barcode)
                }
            }

            priceLists.forEach { price ->
                db.priceListQueries.upsert(
                    ccProducto = price.ccProducto,
                    codigoBarra = price.codigoBarra,
                    nPrecio = price.nPrecio,
                    precio1 = price.precio1,
                    precio2 = price.precio2,
                    precio3 = price.precio3,
                    precio4 = price.precio4,
                    lastSyncedAt = now,
                )
            }

            series.forEach { serie ->
                db.seriesLotQueries.upsert(
                    ccProducto = serie.ccProducto,
                    codigoBarra = serie.codigoBarra,
                    articulo = serie.articulo,
                    lote = serie.lote,
                    serieImei = serie.serieImei,
                    estado = serie.estado.name,
                    lastSyncedAt = now,
                )
            }
        }
    }
}
