package com.easytecno0719.app.data.remote.filemaker.mapper

import com.easytecno0719.app.data.remote.filemaker.dto.FileMakerRecord
import com.easytecno0719.app.data.remote.filemaker.dto.fmString
import com.easytecno0719.app.data.remote.filemaker.dto.fmStringOrEmpty

data class RemoteLicenseRecord(
    val recordId: String,
    val serial: String,
    val deviceId: String?,
    val ipServidor: String?,
)

/** Mapea un registro de "ListSerialesLicencias" (Serial / DeviceID / IPServidor). */
fun FileMakerRecord.toLicenseRecord(): RemoteLicenseRecord {
    val f = fieldData
    return RemoteLicenseRecord(
        recordId = recordId,
        serial = f.fmStringOrEmpty("Serial"),
        deviceId = f.fmString("DeviceID"),
        ipServidor = f.fmString("IPServidor"),
    )
}
