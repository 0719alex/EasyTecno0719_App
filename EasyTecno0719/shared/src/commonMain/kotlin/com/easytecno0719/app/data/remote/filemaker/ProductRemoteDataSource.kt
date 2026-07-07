package com.easytecno0719.app.data.remote.filemaker

import com.easytecno0719.app.core.AppFailure
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.data.remote.filemaker.dto.fmDouble

/**
 * Consulta PUNTUAL (un solo producto) contra FileMaker Data API. A propósito NO se usa
 * para poblar el catálogo local (eso lo hace [com.easytecno0719.app.data.sync.CatalogSyncEngineImpl]
 * en bloque); esta clase existe únicamente para la validación de existencias "justo a
 * tiempo" al confirmar una línea de venta, donde solo interesa el stock de UN producto
 * y se necesita una respuesta rápida.
 */
class ProductRemoteDataSource(
    private val salesApiClient: FileMakerDataApiClient,
) {
    /** Devuelve el valor actual de "Existencias" para [ccProducto] directamente desde FileMaker. */
    suspend fun fetchStock(ccProducto: String): AppResult<Double> {
        val result = salesApiClient.findRecords(
            layout = FileMakerLayouts.PRODUCTOS,
            query = listOf(mapOf("CCPRODUCTO" to ccProducto)),
            limit = 1,
        )

        return when (result) {
            is AppResult.Error -> result
            is AppResult.Success -> {
                val record = result.data.firstOrNull()
                    ?: return AppResult.Error(AppFailure.NotFound("El producto '$ccProducto' ya no existe en el servidor"))
                AppResult.Success(record.fieldData.fmDouble("Existencias"))
            }
        }
    }
}
