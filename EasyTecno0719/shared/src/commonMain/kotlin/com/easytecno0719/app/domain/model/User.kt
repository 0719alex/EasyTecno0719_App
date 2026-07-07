package com.easytecno0719.app.domain.model

/** Usuario de la aplicación (origen: FileMaker "Api Usuarios"). */
data class AppUser(
    val usuario: String,
    val tipoUsuario: String,
)

data class LicenseInfo(
    val serial: String,
    val deviceId: String,
    val ipServidor: String,
    val validated: Boolean,
    val validatedAtEpochMillis: Long?,
)
