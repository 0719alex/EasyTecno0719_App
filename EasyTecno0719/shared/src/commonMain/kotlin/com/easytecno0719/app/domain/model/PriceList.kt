package com.easytecno0719.app.domain.model

/**
 * Lista de precios de un producto (origen: FileMaker "Api Precios Producto").
 * NPrecio identifica la lista (por si un producto tiene más de una fila de precios,
 * p. ej. por moneda o por sucursal).
 */
data class PriceList(
    val ccProducto: String,
    val codigoBarra: String?,
    val nPrecio: String,
    val precio1: Double,
    val precio2: Double,
    val precio3: Double,
    val precio4: Double,
) {
    fun priceFor(selection: PriceSelection): Double = when (selection) {
        PriceSelection.PRECIO_1 -> precio1
        PriceSelection.PRECIO_2 -> precio2
        PriceSelection.PRECIO_3 -> precio3
        PriceSelection.PRECIO_4 -> precio4
    }
}
