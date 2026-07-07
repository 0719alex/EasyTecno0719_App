package com.easytecno0719.app.domain.model

/** Número de serie / IMEI o lote (origen: FileMaker "Api Series"). */
data class SeriesLot(
    val ccProducto: String,
    val codigoBarra: String?,
    val articulo: String?,
    val lote: String?,
    val serieImei: String,
    val estado: SeriesStatus,
)

enum class SeriesStatus {
    DISPONIBLE, VENDIDO, RESERVADO, DAÑADO;

    companion object {
        fun fromRemote(value: String): SeriesStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DISPONIBLE
    }
}
