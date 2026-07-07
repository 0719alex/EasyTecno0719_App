package com.easytecno0719.app.data.remote.filemaker.mapper

import com.easytecno0719.app.data.remote.filemaker.dto.FileMakerRecord
import com.easytecno0719.app.data.remote.filemaker.dto.fmDouble
import com.easytecno0719.app.data.remote.filemaker.dto.fmRepeatingValues
import com.easytecno0719.app.data.remote.filemaker.dto.fmString
import com.easytecno0719.app.data.remote.filemaker.dto.fmStringOrEmpty
import com.easytecno0719.app.domain.model.Client
import com.easytecno0719.app.domain.model.PriceList
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.model.ProductDescriptions
import com.easytecno0719.app.domain.model.SeriesLot
import com.easytecno0719.app.domain.model.SeriesStatus

/** Mapea un registro de la presentación "Api Productos" a [Product]. */
fun FileMakerRecord.toProduct(): Product {
    val f = fieldData
    return Product(
        ccProducto = f.fmStringOrEmpty("CCPRODUCTO"),
        articulo = f.fmStringOrEmpty("Articulo"),
        categoria = f.fmString("Categoría") ?: f.fmString("Categoria"),
        imagenUrl = f.fmString("Contenedor de archivos"),
        existencias = f.fmDouble("Existencias"),
        descripciones = ProductDescriptions(
            descripcion1 = f.fmString("Descripción 1") ?: f.fmString("Descripcion 1"),
            descripcion2 = f.fmString("Descripcion 2"),
            descripcion3 = f.fmString("Descripcion 3"),
            descripcion4 = f.fmString("Descripcion 4"),
        ),
        estadoArticulo = f.fmString("Estado de Articulo"),
        undXCaja = f.fmDouble("UNDXCAJA").takeIf { it > 0 } ?: 1.0,
        undXPaq = f.fmDouble("UNDXPAQ").takeIf { it > 0 } ?: 1.0,
        porcentajeIsv = f.fmDouble("Porcentaje ISV"),
        barcodes = f.fmRepeatingValues("Codigo de Barra"),
    )
}

/** Mapea un registro de la presentación "Api Precios Producto" a [PriceList]. */
fun FileMakerRecord.toPriceList(): PriceList {
    val f = fieldData
    return PriceList(
        ccProducto = f.fmStringOrEmpty("CCProducto"),
        codigoBarra = f.fmString("CodigoBarra"),
        nPrecio = f.fmString("NPrecio") ?: "1",
        precio1 = f.fmDouble("Precio 1"),
        precio2 = f.fmDouble("Precio 2"),
        precio3 = f.fmDouble("Precio 3"),
        precio4 = f.fmDouble("Precio 4"),
    )
}

/** Mapea un registro de la presentación "Api Series" a [SeriesLot]. */
fun FileMakerRecord.toSeriesLot(): SeriesLot {
    val f = fieldData
    return SeriesLot(
        ccProducto = f.fmStringOrEmpty("CCProducto"),
        codigoBarra = f.fmString("CodigoBarra"),
        articulo = f.fmString("Articulo"),
        lote = f.fmString("Lote"),
        serieImei = f.fmStringOrEmpty("Serie_Imei"),
        estado = SeriesStatus.fromRemote(f.fmString("Estado") ?: "DISPONIBLE"),
    )
}

/** Mapea un registro de la presentación "Api Clientes" a [Client]. */
fun FileMakerRecord.toClient(): Client {
    val f = fieldData
    return Client(
        idCliente = f.fmStringOrEmpty("CCCLIENTE"),
        nombre = f.fmStringOrEmpty("Nombre de Cliente"),
        direccion1 = f.fmString("Direccion 1"),
        direccion2 = f.fmString("Direccion 2"),
        identidad = f.fmString("Identidad"),
        rtn = f.fmString("RTN"),
        personaContacto = f.fmString("Persona de Contacto"),
        telefonoMovil = f.fmString("Telefono móvil") ?: f.fmString("Telefono movil"),
        telefonoContacto = f.fmString("Telefono Contacto"),
        saldoPorCobrar = f.fmDouble("SaldoxCobrar"),
    )
}

/** Mapea el encabezado de "Api Facturas" a un [Client] mínimo (respaldo si aún no existe en "Api Clientes"). */
fun FileMakerRecord.toClientFromInvoice(): Client {
    val f = fieldData
    return Client(
        idCliente = f.fmStringOrEmpty("IDC Cliente"),
        nombre = f.fmStringOrEmpty("Nombre de Cliente"),
    )
}

/** Mapea un registro de "Api Usuarios" -> (usuario, contraseñaPlana, tipoUsuario). */
fun FileMakerRecord.toUserTriple(): Triple<String, String, String> {
    val f = fieldData
    return Triple(
        f.fmStringOrEmpty("usuario"),
        f.fmStringOrEmpty("contraseña"),
        f.fmStringOrEmpty("Tipo de usuario"),
    )
}
