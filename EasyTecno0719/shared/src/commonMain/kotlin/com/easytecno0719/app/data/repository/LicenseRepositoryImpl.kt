package com.easytecno0719.app.data.repository

import com.easytecno0719.app.core.AppFailure
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.core.time.currentTimeMillis
import com.easytecno0719.app.data.local.datasource.LicenseLocalDataSource
import com.easytecno0719.app.data.remote.filemaker.FileMakerDataApiClient
import com.easytecno0719.app.data.remote.filemaker.FileMakerDatabaseConfig
import com.easytecno0719.app.data.remote.filemaker.FileMakerLayouts
import com.easytecno0719.app.data.remote.filemaker.mapper.toLicenseRecord
import com.easytecno0719.app.domain.model.LicenseInfo
import com.easytecno0719.app.domain.repository.LicenseRepository
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Valida la licencia UNA sola vez contra "ListSerialesLicencias" (base de datos
 * SerialesLicencias) y persiste el resultado local para que la app nunca vuelva
 * a pedirla, incluso sin conexión, mientras el [LicenseInfo.validated] sea true.
 */
class LicenseRepositoryImpl(
    private val local: LicenseLocalDataSource,
    private val licensingApiClient: FileMakerDataApiClient,
    private val licensingConfig: FileMakerDatabaseConfig,
) : LicenseRepository {

    override suspend fun isValidated(): Boolean = local.getState()?.validated == true

    override suspend fun getState(): LicenseInfo? = local.getState()

    override suspend fun validateLicense(serial: String, deviceId: String): AppResult<LicenseInfo> {
        local.getState()?.takeIf { it.validated }?.let { return AppResult.Success(it) }

        val findResult = licensingApiClient.findRecords(
            layout = FileMakerLayouts.SERIALES_LICENCIAS,
            query = listOf(mapOf("Serial" to serial)),
            limit = 1,
        )

        val record = when (findResult) {
            is AppResult.Error -> return AppResult.Error(findResult.failure)
            is AppResult.Success -> findResult.data.firstOrNull()
                ?: return AppResult.Error(AppFailure.LicenseInvalid("El serial '$serial' no existe"))
        }

        val remote = record.toLicenseRecord()
        val remoteDeviceId = remote.deviceId?.trim().orEmpty()

        when {
            remoteDeviceId.isBlank() -> {
                // Primera activación: asociamos este serial al dispositivo actual.
                val updateResult = licensingApiClient.updateRecord(
                    layout = FileMakerLayouts.SERIALES_LICENCIAS,
                    recordId = remote.recordId,
                    fieldData = buildJsonObject {
                        put("DeviceID", deviceId)
                        put("IPServidor", licensingConfig.host)
                    },
                )
                if (updateResult is AppResult.Error) return AppResult.Error(updateResult.failure)
            }
            remoteDeviceId != deviceId -> {
                return AppResult.Error(
                    AppFailure.LicenseInvalid("El serial '$serial' ya está activado en otro dispositivo"),
                )
            }
            // remoteDeviceId == deviceId -> ya estaba activado en este mismo dispositivo, se permite.
        }

        val info = LicenseInfo(
            serial = serial,
            deviceId = deviceId,
            ipServidor = licensingConfig.host,
            validated = true,
            validatedAtEpochMillis = currentTimeMillis(),
        )
        local.save(info)
        return AppResult.Success(info)
    }
}
