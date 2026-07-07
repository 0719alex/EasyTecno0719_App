package com.easytecno0719.app.domain.usecase

import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.repository.ProductRepository

/** Resultado de validar existencias justo antes de agregar un producto a la factura. */
sealed class StockCheckResult {
    /** Hay suficiente stock. [stock] es el valor usado para decidir (real del servidor u offline). */
    data class Sufficient(val stock: Double, val checkedOnline: Boolean) : StockCheckResult()

    /** No hay suficiente stock. [stock] es la existencia real conocida (servidor u offline). */
    data class Insufficient(val stock: Double, val checkedOnline: Boolean) : StockCheckResult()
}

/**
 * Validación de existencias "justo a tiempo" (Just-In-Time): se ejecuta SOLO al confirmar
 * el botón "Agregar" en la ventana de configuración de un producto, nunca al buscar ni
 * al escribir la cantidad (eso sería demasiadas llamadas de red).
 *
 * 1. Intenta consultar el stock real de ESE producto directamente en FileMaker Data API.
 * 2. Si responde: compara contra la cantidad solicitada y corrige el caché local con el
 *    valor real (para que el resto de la app —listas, otros carritos— quede al día).
 * 3. Si falla por red/timeout (o cualquier excepción): cae a validar solo contra el
 *    stock local ya cacheado (offline-first) — la venta NO se bloquea solo por no
 *    tener internet en ese instante.
 */
class ValidateStockUseCase(
    private val productRepository: ProductRepository,
) {
    suspend operator fun invoke(
        ccProducto: String,
        cantidadSolicitada: Double,
        stockLocalConocido: Double,
    ): StockCheckResult = try {
        when (val remote = productRepository.fetchRemoteStock(ccProducto)) {
            is AppResult.Success -> {
                val realStock = remote.data
                productRepository.updateLocalStock(ccProducto, realStock)
                resolve(realStock, cantidadSolicitada, checkedOnline = true)
            }
            is AppResult.Error -> resolve(stockLocalConocido, cantidadSolicitada, checkedOnline = false)
        }
    } catch (t: Throwable) {
        // Sin conexión, timeout, o cualquier otro problema inesperado: no se bloquea la
        // venta, se valida offline contra lo que ya se tiene guardado localmente.
        resolve(stockLocalConocido, cantidadSolicitada, checkedOnline = false)
    }

    private fun resolve(stock: Double, cantidadSolicitada: Double, checkedOnline: Boolean): StockCheckResult =
        if (stock >= cantidadSolicitada) {
            StockCheckResult.Sufficient(stock, checkedOnline)
        } else {
            StockCheckResult.Insufficient(stock, checkedOnline)
        }
}
