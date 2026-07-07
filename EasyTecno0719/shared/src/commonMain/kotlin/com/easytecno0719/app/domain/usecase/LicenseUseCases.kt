package com.easytecno0719.app.domain.usecase

import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.model.LicenseInfo
import com.easytecno0719.app.domain.repository.LicenseRepository

/**
 * Caso de uso de validación de licencia. La UI debe invocar [isAlreadyValidated]
 * al arrancar la app; solo si devuelve false se debe mostrar la pantalla de
 * activación y llamar a [invoke] con el serial ingresado por el usuario.
 */
class ValidateLicenseUseCase(
    private val licenseRepository: LicenseRepository,
) {
    suspend fun isAlreadyValidated(): Boolean = licenseRepository.isValidated()

    suspend operator fun invoke(serial: String, deviceId: String): AppResult<LicenseInfo> {
        if (serial.isBlank()) {
            return AppResult.Error(com.easytecno0719.app.core.AppFailure.Validation("El serial no puede estar vacío"))
        }
        return licenseRepository.validateLicense(serial.trim(), deviceId)
    }
}
