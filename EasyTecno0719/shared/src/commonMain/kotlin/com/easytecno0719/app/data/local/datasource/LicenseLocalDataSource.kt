package com.easytecno0719.app.data.local.datasource

import com.easytecno0719.app.data.local.mapper.toDomain
import com.easytecno0719.app.database.AppDatabase
import com.easytecno0719.app.domain.model.LicenseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LicenseLocalDataSource(
    private val db: AppDatabase,
) {
    private val ioDispatcher = Dispatchers.IO

    suspend fun getState(): LicenseInfo? = withContext(ioDispatcher) {
        db.licenseStateQueries.selectState().executeAsOneOrNull()?.toDomain()
    }

    suspend fun save(info: LicenseInfo) {
        withContext(ioDispatcher) {
            db.licenseStateQueries.upsert(
                serial = info.serial,
                deviceId = info.deviceId,
                ipServidor = info.ipServidor,
                validated = if (info.validated) 1 else 0,
                validatedAt = info.validatedAtEpochMillis,
            )
        }
    }
}
