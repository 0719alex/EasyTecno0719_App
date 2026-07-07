package com.easytecno0719.app.domain.model

/** Estado de sincronización de una venta local con FileMaker Data API. */
enum class SyncStatus {
    PENDING, SYNCING, SYNCED, FAILED
}

/** Tipo de factura (campo "Tipo" en Api Facturas). */
enum class InvoiceType(val label: String) {
    ALBARAN("Albarán"),
    ORIGINAL("Original"),
    CREDITO("Crédito");

    companion object {
        fun fromLabel(label: String): InvoiceType =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: ORIGINAL
    }
}

/** Método de pago (campo "Metodo" en Api Facturas). */
enum class PaymentMethod(val label: String) {
    EFECTIVO("Efectivo"),
    CHEQUE("Cheque"),
    TARJETA("Tarjeta de débito/crédito"),
    TRANSFERENCIA("Transferencia bancaria"),
    MULTI_PAGO("Multi-Pago");

    companion object {
        fun fromLabel(label: String): PaymentMethod =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: EFECTIVO
    }
}

/**
 * Encabezado de una venta local. Se identifica por [localId] (UUID generado en el
 * dispositivo) porque la venta puede existir localmente antes de que FileMaker le
 * asigne un IDFACTURA definitivo (se guarda en [idFacturaRemote] tras el push).
 */
data class SaleHeader(
    val localId: String,
    val idFacturaRemote: String?,
    val idCliente: String,
    val nombreCliente: String,
    val tipo: InvoiceType,
    val vendedor: String,
    val cajero: String,
    val metodoPago: PaymentMethod,
    val fechaCobroEpochMillis: Long,
    val subtotal: Double,
    val impuestos: Double,
    val total: Double,
    val syncStatus: SyncStatus,
    val syncAttempts: Int,
    val syncError: String?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val details: List<SaleDetail> = emptyList(),
)

/** Línea de detalle de venta (equivale a "Api DetalleFacturas"). */
data class SaleDetail(
    val localId: String,
    val saleHeaderLocalId: String,
    val ccProducto: String,
    val codigoBarra: String?,
    val articulo: String,
    val nPrecio: String,
    val descuentoProducto: Double,
    val exentoGrabado: String,
    val imeiSerie: String?,
    val seleccionPrecio: PriceSelection,
    val precioUnidad: Double,
    val cantidad: Double,
    val undFac: Double,
    val totalLinea: Double,
)

/** Petición de dominio para crear una nueva venta a partir del carrito de la UI. */
data class NewSaleRequest(
    val idCliente: String,
    val nombreCliente: String,
    val tipo: InvoiceType,
    val vendedor: String,
    val cajero: String,
    val metodoPago: PaymentMethod,
    val lines: List<NewSaleLineRequest>,
)

data class NewSaleLineRequest(
    val product: Product,
    val nPrecio: String = "1",
    val seleccionPrecio: PriceSelection,
    val cantidad: Double,
    val descuentoProducto: Double = 0.0,
    val exentoGrabado: String = "GRABADO",
    val imeiSerie: String? = null,
)

/**
 * Venta ya "calculada" (precios y totales resueltos por
 * [com.easytecno0719.app.domain.service.SaleCalculator]), lista para persistir
 * transaccionalmente en la base de datos local con estado PENDING.
 */
data class PreparedSale(
    val idCliente: String,
    val nombreCliente: String,
    val tipo: InvoiceType,
    val vendedor: String,
    val cajero: String,
    val metodoPago: PaymentMethod,
    val fechaCobroEpochMillis: Long,
    val subtotal: Double,
    val impuestos: Double,
    val total: Double,
    val lines: List<PreparedSaleLine>,
)

data class PreparedSaleLine(
    val ccProducto: String,
    val codigoBarra: String?,
    val articulo: String,
    val nPrecio: String,
    val descuentoProducto: Double,
    val exentoGrabado: String,
    val imeiSerie: String?,
    val seleccionPrecio: PriceSelection,
    val precioUnidad: Double,
    val cantidad: Double,
    val undFac: Double,
    val totalLinea: Double,
)
