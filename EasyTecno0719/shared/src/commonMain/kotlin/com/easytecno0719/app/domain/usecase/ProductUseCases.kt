package com.easytecno0719.app.domain.usecase

import com.easytecno0719.app.domain.model.PriceList
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.model.SeriesLot
import com.easytecno0719.app.domain.repository.ProductRepository

/** Búsqueda rápida de productos por nombre, código interno o código de barras. */
class SearchProductsUseCase(
    private val productRepository: ProductRepository,
) {
    suspend operator fun invoke(query: String): List<Product> {
        if (query.isBlank()) return emptyList()
        return productRepository.search(query)
    }
}

/** Resuelve un producto por escaneo/lectura exacta de código de barras (lector físico o cámara). */
class FindProductByBarcodeUseCase(
    private val productRepository: ProductRepository,
) {
    suspend operator fun invoke(barcode: String): Product? =
        productRepository.findByBarcode(barcode.trim())
}

data class ProductPricingInfo(
    val product: Product,
    val priceList: PriceList?,
    val availableSeries: List<SeriesLot>,
)

/** Trae en una sola llamada todo lo necesario para agregar un producto al carrito de venta. */
class GetProductPricingInfoUseCase(
    private val productRepository: ProductRepository,
) {
    suspend operator fun invoke(ccProducto: String, nPrecio: String = "1"): ProductPricingInfo? {
        val product = productRepository.getById(ccProducto) ?: return null
        val priceList = productRepository.getPriceList(ccProducto, nPrecio)
        val series = productRepository.getAvailableSeries(ccProducto)
        return ProductPricingInfo(product, priceList, series)
    }
}
