package com.easytecno0719.app.domain.usecase

import com.easytecno0719.app.core.AppFailure
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.core.time.currentTimeMillis
import com.easytecno0719.app.domain.model.NewSaleRequest
import com.easytecno0719.app.domain.model.PreparedSale
import com.easytecno0719.app.domain.model.PreparedSaleLine
import com.easytecno0719.app.domain.model.SaleHeader
import com.easytecno0719.app.domain.repository.ProductRepository
import com.easytecno0719.app.domain.repository.SaleRepository
import com.easytecno0719.app.domain.service.SaleCalculator

/**
 * Orquesta la creación de una venta:
 * 1. Búsqueda de la lista de precio vigente por producto (ya cacheada localmente).
 * 2. Cálculo de totales (impuestos, descuentos, conversión de unidades por caja/paquete).
 * 3. Guardado transaccional en la base de datos local con estado PENDING.
 *
 * Ninguna de estas operaciones requiere conexión a internet.
 */
class CreateSaleUseCase(
    private val productRepository: ProductRepository,
    private val saleRepository: SaleRepository,
    private val saleCalculator: SaleCalculator = SaleCalculator(),
) {
    suspend operator fun invoke(request: NewSaleRequest): AppResult<SaleHeader> {
        if (request.lines.isEmpty()) {
            return AppResult.Error(AppFailure.Validation("La venta debe tener al menos un producto"))
        }

        val computedLines = mutableListOf<PreparedSaleLine>()
        val lineResults = mutableListOf<SaleCalculator.LineResult>()

        for (line in request.lines) {
            if (line.cantidad <= 0.0) {
                return AppResult.Error(
                    AppFailure.Validation("La cantidad de '${line.product.articulo}' debe ser mayor a 0"),
                )
            }

            val priceList = productRepository.getPriceList(line.product.ccProducto, line.nPrecio)
                ?: return AppResult.Error(
                    AppFailure.Validation("No hay lista de precios '${line.nPrecio}' para '${line.product.articulo}'"),
                )

            val result = saleCalculator.calculateLine(
                SaleCalculator.LineInput(
                    product = line.product,
                    priceList = priceList,
                    seleccionPrecio = line.seleccionPrecio,
                    cantidad = line.cantidad,
                    descuentoProducto = line.descuentoProducto,
                    exentoGrabado = line.exentoGrabado,
                ),
            )
            lineResults += result

            computedLines += PreparedSaleLine(
                ccProducto = line.product.ccProducto,
                codigoBarra = line.product.barcodes.firstOrNull(),
                articulo = line.product.descriptionFor(line.seleccionPrecio),
                nPrecio = line.nPrecio,
                descuentoProducto = line.descuentoProducto,
                exentoGrabado = line.exentoGrabado,
                imeiSerie = line.imeiSerie,
                seleccionPrecio = line.seleccionPrecio,
                precioUnidad = result.precioUnidad,
                cantidad = line.cantidad,
                undFac = result.undFac,
                totalLinea = result.totalLinea,
            )
        }

        val totals = saleCalculator.calculateTotals(lineResults)

        val prepared = PreparedSale(
            idCliente = request.idCliente,
            nombreCliente = request.nombreCliente,
            tipo = request.tipo,
            vendedor = request.vendedor,
            cajero = request.cajero,
            metodoPago = request.metodoPago,
            fechaCobroEpochMillis = currentTimeMillis(),
            subtotal = totals.subtotal,
            impuestos = totals.impuestos,
            total = totals.total,
            lines = computedLines,
        )

        return saleRepository.createSale(prepared)
    }
}
