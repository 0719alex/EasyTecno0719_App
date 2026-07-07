package com.easytecno0719.app.data.remote.filemaker.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** Sobre estándar de toda respuesta de FileMaker Data API. */
@Serializable
data class FileMakerEnvelope<T>(
    val response: T? = null,
    val messages: List<FileMakerMessage> = emptyList(),
) {
    val isSuccess: Boolean get() = messages.firstOrNull()?.code == "0"
    val errorCode: String? get() = messages.firstOrNull()?.code
    val errorMessage: String? get() = messages.firstOrNull()?.message
}

@Serializable
data class FileMakerMessage(
    val code: String,
    val message: String,
)

@Serializable
data class SessionResponse(
    val token: String? = null,
)

@Serializable
data class RecordsResponse(
    val dataInfo: DataInfo? = null,
    val data: List<FileMakerRecord> = emptyList(),
)

@Serializable
data class DataInfo(
    val database: String? = null,
    val layout: String? = null,
    val table: String? = null,
    val totalRecordCount: Long = 0,
    val foundCount: Long = 0,
    val returnedCount: Long = 0,
)

@Serializable
data class FileMakerRecord(
    val fieldData: JsonObject,
    val portalData: JsonObject? = null,
    val recordId: String,
    val modId: String,
)

@Serializable
data class CreateRecordResponse(
    val recordId: String? = null,
    val modId: String? = null,
)

/** Bien conocidos códigos de error de FileMaker Data API que el motor de sync interpreta. */
object FileMakerErrorCodes {
    const val OK = "0"
    const val INVALID_TOKEN = "952"
    const val NO_RECORDS_MATCH_FIND = "401"
    const val RECORD_MISSING = "101"
}
