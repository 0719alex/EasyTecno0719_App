package com.easytecno0719.app.data.local.mapper

import com.easytecno0719.app.database.AppUserEntity
import com.easytecno0719.app.database.ClientEntity
import com.easytecno0719.app.database.LicenseStateEntity
import com.easytecno0719.app.database.PriceListEntity
import com.easytecno0719.app.database.ProductEntity
import com.easytecno0719.app.database.SaleDetailEntity
import com.easytecno0719.app.database.SaleHeaderEntity
import com.easytecno0719.app.database.SeriesLotEntity
import com.easytecno0719.app.domain.model.AppUser
import com.easytecno0719.app.domain.model.Client
import com.easytecno0719.app.domain.model.InvoiceType
import com.easytecno0719.app.domain.model.LicenseInfo
import com.easytecno0719.app.domain.model.PaymentMethod
import com.easytecno0719.app.domain.model.PriceList
import com.easytecno0719.app.domain.model.PriceSelection
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.model.ProductDescriptions
import com.easytecno0719.app.domain.model.SaleDetail
import com.easytecno0719.app.domain.model.SaleHeader
import com.easytecno0719.app.domain.model.SeriesLot
import com.easytecno0719.app.domain.model.SeriesStatus
import com.easytecno0719.app.domain.model.SyncStatus

fun ProductEntity.toDomain(barcodes: List<String>): Product = Product(
    ccProducto = ccProducto,
    articulo = articulo,
    categoria = categoria,
    imagenUrl = imagenUrl,
    existencias = existencias,
    descripciones = ProductDescriptions(descripcion1, descripcion2, descripcion3, descripcion4),
    estadoArticulo = estadoArticulo,
    undXCaja = undXCaja,
    undXPaq = undXPaq,
    porcentajeIsv = porcentajeIsv,
    barcodes = barcodes,
)

fun PriceListEntity.toDomain(): PriceList = PriceList(
    ccProducto = ccProducto,
    codigoBarra = codigoBarra,
    nPrecio = nPrecio,
    precio1 = precio1,
    precio2 = precio2,
    precio3 = precio3,
    precio4 = precio4,
)

fun SeriesLotEntity.toDomain(): SeriesLot = SeriesLot(
    ccProducto = ccProducto,
    codigoBarra = codigoBarra,
    articulo = articulo,
    lote = lote,
    serieImei = serieImei,
    estado = SeriesStatus.fromRemote(estado),
)

fun ClientEntity.toDomain(): Client = Client(
    idCliente = idCliente,
    nombre = nombre,
    direccion1 = direccion1,
    direccion2 = direccion2,
    identidad = identidad,
    rtn = rtn,
    personaContacto = personaContacto,
    telefonoMovil = telefonoMovil,
    telefonoContacto = telefonoContacto,
    saldoPorCobrar = saldoPorCobrar,
)

fun AppUserEntity.toDomain(): AppUser = AppUser(usuario = usuario, tipoUsuario = tipoUsuario)

fun LicenseStateEntity.toDomain(): LicenseInfo = LicenseInfo(
    serial = serial,
    deviceId = deviceId,
    ipServidor = ipServidor,
    validated = validated == 1L,
    validatedAtEpochMillis = validatedAt,
)

fun SaleHeaderEntity.toDomain(details: List<SaleDetail>): SaleHeader = SaleHeader(
    localId = localId,
    idFacturaRemote = idFacturaRemote,
    idCliente = idCliente,
    nombreCliente = nombreCliente,
    tipo = InvoiceType.fromLabel(tipo),
    vendedor = vendedor,
    cajero = cajero,
    metodoPago = PaymentMethod.fromLabel(metodoPago),
    fechaCobroEpochMillis = fechaCobro,
    subtotal = subtotal,
    impuestos = impuestos,
    total = total,
    syncStatus = SyncStatus.valueOf(syncStatus),
    syncAttempts = syncAttempts.toInt(),
    syncError = syncError,
    createdAtEpochMillis = createdAt,
    updatedAtEpochMillis = updatedAt,
    details = details,
)

fun SaleDetailEntity.toDomain(): SaleDetail = SaleDetail(
    localId = localId,
    saleHeaderLocalId = saleHeaderLocalId,
    ccProducto = ccProducto,
    codigoBarra = codigoBarra,
    articulo = articulo,
    nPrecio = nPrecio,
    descuentoProducto = descuentoProducto,
    exentoGrabado = exentoGrabado,
    imeiSerie = imeiSerie,
    seleccionPrecio = PriceSelection.fromLabel(seleccionPrecio),
    precioUnidad = precioUnidad,
    cantidad = cantidad,
    undFac = undFac,
    totalLinea = totalLinea,
)
