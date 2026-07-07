package com.easytecno0719.app.data.remote.filemaker.mapper

import com.easytecno0719.app.domain.model.SaleDetail
import com.easytecno0719.app.domain.model.SaleHeader
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Construye el payload JSON (`fieldData`) que se envía a FileMaker Data API para
 * crear el encabezado de factura y cada línea de detalle a partir de una
 * [SaleHeader] local en estado PENDING.
 */
object SalePayloadMapper {

    fun toFacturaFieldData(sale: SaleHeader): JsonObject = buildJsonObject {
        put("IDC Cliente", sale.idCliente)
        put("Nombre de Cliente", sale.nombreCliente)
        put("Tipo", sale.tipo.label)
        put("Vendedor", sale.vendedor)
        put("Cajero", sale.cajero)
        put("Metodo", sale.metodoPago.label)
        put("Fecha Cobro", sale.fechaCobroEpochMillis.toFileMakerDate())
    }

    fun toDetalleFieldData(detail: SaleDetail, idFacturaRemote: String): JsonObject = buildJsonObject {
        put("CCPRODUCTO", detail.ccProducto)
        put("CodigoBarra", detail.codigoBarra ?: "")
        put("Articulo", detail.articulo)
        put("IDFACTURA", idFacturaRemote)
        put("NPrecio", detail.nPrecio)
        put("DescuentoProducto", detail.descuentoProducto.toString())
        put("Excento_Grabado", detail.exentoGrabado)
        put("IMEI_Serie", detail.imeiSerie ?: "")
        put("Seleccion de Precio", detail.seleccionPrecio.toLabel())
        put("Precio Unidad", detail.precioUnidad.toString())
        put("Cant", detail.cantidad.toString())
        // UND_FAC es un campo calculado en FileMaker (Case sobre Seleccion de Precio);
        // se envía igualmente por trazabilidad, FileMaker recalculará si el campo es calculado.
        put("UND_FAC", detail.undFac.toString())
    }

    /**
     * FileMaker Data API espera fechas en formato MM/dd/yyyy (configuración regional US por defecto).
     *
     * Se calcula con aritmética pura (algoritmo de Howard Hinnant, dominio público) en vez de usar
     * `kotlinx-datetime`, para no depender de una API que ha tenido cambios importantes entre
     * versiones (`Instant`/`Clock` movidos a `kotlin.time`, renombres de propiedades, etc.).
     * La fecha se calcula en UTC; para un campo de "fecha de cobro" esto es suficientemente preciso.
     */
    private fun Long.toFileMakerDate(): String {
        val epochDay = this.floorDiv(MILLIS_PER_DAY)
        val (year, month, day) = civilDateFromEpochDay(epochDay)
        return "${month.toString().padStart(2, '0')}/${day.toString().padStart(2, '0')}/$year"
    }

    private const val MILLIS_PER_DAY = 86_400_000L

    /** http://howardhinnant.github.io/date_algorithms.html#civil_from_days (dominio público). */
    private fun civilDateFromEpochDay(epochDay: Long): Triple<Int, Int, Int> {
        val z = epochDay + 719468
        val era = z.floorDiv(146097L)
        val dayOfEra = z - era * 146097L
        val yearOfEra = (dayOfEra - dayOfEra / 1460 + dayOfEra / 36524 - dayOfEra / 146096) / 365
        val year = yearOfEra + era * 400
        val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
        val mp = (5 * dayOfYear + 2) / 153
        val day = dayOfYear - (153 * mp + 2) / 5 + 1
        val month = if (mp < 10) mp + 3 else mp - 9
        val finalYear = if (month <= 2) year + 1 else year
        return Triple(finalYear.toInt(), month.toInt(), day.toInt())
    }
}
