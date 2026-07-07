package com.easytecno0719.app.domain.service

import com.easytecno0719.app.domain.model.PriceList
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.model.PriceSelection

/**
 * Servicio de dominio puro (sin efectos secundarios) que centraliza las reglas de
 * cálculo de una línea/factura de venta. Se usa tanto para persistir la venta como
 * para mostrar el total en vivo en la UI mientras el usuario arma el carrito.
 */
class SaleCalculator {

    data class LineInput(
        val product: Product,
        val priceList: PriceList?,
        val seleccionPrecio: PriceSelection,
        val cantidad: Double,
        val descuentoProducto: Double,
        val exentoGrabado: String,
    )

    data class LineResult(
        val precioUnidad: Double,
        val undFac: Double,
        val montoExento: Double,
        val montoGrabado: Double,
        val impuesto: Double,
        val totalLinea: Double,
    )

    data class SaleTotals(
        val subtotal: Double,
        val impuestos: Double,
        val total: Double,
    )

    fun calculateLine(input: LineInput): LineResult {
        val precioUnidad = input.priceList?.priceFor(input.seleccionPrecio) ?: 0.0
        val undFac = input.cantidad * input.product.unitFactorFor(input.seleccionPrecio)
        val bruto = (precioUnidad * input.cantidad) - input.descuentoProducto
        val esExento = input.exentoGrabado.equals("EXENTO", ignoreCase = true)
        val montoExento = if (esExento) bruto else 0.0
        val montoGrabado = if (esExento) 0.0 else bruto
        val impuesto = if (esExento) 0.0 else montoGrabado * (input.product.porcentajeIsv / 100.0)
        val totalLinea = bruto + impuesto
        return LineResult(
            precioUnidad = precioUnidad,
            undFac = undFac,
            montoExento = montoExento,
            montoGrabado = montoGrabado,
            impuesto = impuesto,
            totalLinea = totalLinea,
        )
    }

    fun calculateTotals(lines: List<LineResult>): SaleTotals {
        val subtotal = lines.sumOf { it.montoExento + it.montoGrabado }
        val impuestos = lines.sumOf { it.impuesto }
        val total = subtotal + impuestos
        return SaleTotals(subtotal = subtotal, impuestos = impuestos, total = total)
    }
}
