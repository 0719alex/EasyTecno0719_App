package com.easytecno0719.app.domain.repository

import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.model.LicenseInfo

interface LicenseRepository {
    /** true si ya se validó exitosamente en este dispositivo (no se debe volver a pedir). */
    suspend fun isValidated(): Boolean

    suspend fun getState(): LicenseInfo?

    /**
     * Valida [serial] contra "SerialesLicencias" (ListSerialesLicencias) verificando
     * que el DeviceID coincida o esté libre para asociarse, y que el IPServidor
     * corresponda al servidor configurado. Se ejecuta una única vez y el resultado
     * se persiste localmente.
     */
    suspend fun validateLicense(serial: String, deviceId: String): AppResult<LicenseInfo>
}
