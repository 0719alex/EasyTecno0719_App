package com.easytecno0719.app.domain.model

/**
 * Modelo de dominio de un producto del catálogo (independiente de FileMaker/SQLDelight).
 * Los campos UNDXCAJA/UNDXPAQ se usan para calcular cuántas unidades reales se
 * descuentan de existencia según la lista de precio seleccionada (ver [PriceSelection]).
 */
data class Product(
    val ccProducto: String,
    val articulo: String,
    val categoria: String?,
    val imagenUrl: String?,
    val existencias: Double,
    val descripciones: ProductDescriptions,
    val estadoArticulo: String?,
    val undXCaja: Double,
    val undXPaq: Double,
    val porcentajeIsv: Double,
    val barcodes: List<String> = emptyList(),
) {
    /**
     * Descripción a mostrar en la venta según la lista de precio elegida
     * (Descripción 1..4 corresponden a Precio 1..4 en FileMaker).
     */
    fun descriptionFor(selection: PriceSelection): String = when (selection) {
        PriceSelection.PRECIO_1 -> descripciones.descripcion1 ?: articulo
        PriceSelection.PRECIO_2 -> descripciones.descripcion2 ?: articulo
        PriceSelection.PRECIO_3 -> descripciones.descripcion3 ?: articulo
        PriceSelection.PRECIO_4 -> descripciones.descripcion4 ?: articulo
    }

    /**
     * Factor de conversión de unidades vendidas -> unidades reales de inventario.
     * Replica la fórmula UND_FAC de FileMaker:
     * PRECIO 1 -> cant * 1 | PRECIO 2 -> cant * UNDXPAQ | PRECIO 3/4 -> cant * UNDXCAJA
     */
    fun unitFactorFor(selection: PriceSelection): Double = when (selection) {
        PriceSelection.PRECIO_1 -> 1.0
        PriceSelection.PRECIO_2 -> undXPaq
        PriceSelection.PRECIO_3 -> undXCaja
        PriceSelection.PRECIO_4 -> undXCaja
    }
}

data class ProductDescriptions(
    val descripcion1: String?,
    val descripcion2: String?,
    val descripcion3: String?,
    val descripcion4: String?,
)

/**
 * Selección de lista de precio disponible al vender (Precio 1 a Precio 4 en FileMaker).
 */
enum class PriceSelection {
    PRECIO_1, PRECIO_2, PRECIO_3, PRECIO_4;

    companion object {
        fun fromLabel(label: String): PriceSelection = when (label.trim().uppercase()) {
            "PRECIO 1", "1" -> PRECIO_1
            "PRECIO 2", "2" -> PRECIO_2
            "PRECIO 3", "3" -> PRECIO_3
            "PRECIO 4", "4" -> PRECIO_4
            else -> PRECIO_1
        }
    }

    fun toLabel(): String = when (this) {
        PRECIO_1 -> "PRECIO 1"
        PRECIO_2 -> "PRECIO 2"
        PRECIO_3 -> "PRECIO 3"
        PRECIO_4 -> "PRECIO 4"
    }
}
