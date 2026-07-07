package com.easytecno0719.app.domain.model

/** Cliente (origen: FileMaker "Api Clientes"). */
data class Client(
    val idCliente: String,
    val nombre: String,
    val direccion1: String? = null,
    val direccion2: String? = null,
    val identidad: String? = null,
    val rtn: String? = null,
    val personaContacto: String? = null,
    val telefonoMovil: String? = null,
    val telefonoContacto: String? = null,
    val saldoPorCobrar: Double = 0.0,
)
