package com.easytecno0719.app.data.remote.filemaker

import com.easytecno0719.app.core.AppFailure
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.data.remote.filemaker.dto.CreateRecordResponse
import com.easytecno0719.app.data.remote.filemaker.dto.FileMakerEnvelope
import com.easytecno0719.app.data.remote.filemaker.dto.FileMakerErrorCodes
import com.easytecno0719.app.data.remote.filemaker.dto.FileMakerRecord
import com.easytecno0719.app.data.remote.filemaker.dto.RecordsResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Cliente genérico de FileMaker Data API para UNA base de datos. Encapsula:
 *  - Inyección automática del header `Authorization: Bearer {token}`.
 *  - Reintento automático (una vez) cuando FileMaker responde 952 (token inválido/expirado).
 *  - Paginación de `GET /records` y construcción de queries de `_find`.
 *
 * Esta clase es usada por el motor de sincronización tanto para el Pull (catálogo)
 * como para el Push (ventas pendientes).
 */
class FileMakerDataApiClient(
    private val httpClient: HttpClient,
    private val config: FileMakerDatabaseConfig,
    private val sessionManager: FileMakerSessionManager,
) {

    suspend fun getAllRecords(layout: String, pageSize: Int = 200): AppResult<List<FileMakerRecord>> {
        val allRecords = mutableListOf<FileMakerRecord>()
        var offset = 1L

        while (true) {
            val pageResult = authorizedRequest<RecordsResponse>(
                method = HttpMethod.Get,
                url = "${config.baseUrl}/layouts/${layout.encodeLayout()}/records?_offset=$offset&_limit=$pageSize",
            )

            when (pageResult) {
                is AppResult.Error -> {
                    // Sin resultados no es un error de negocio: la tabla puede estar vacía.
                    return if (pageResult.failure is AppFailure.NotFound) {
                        AppResult.Success(allRecords)
                    } else {
                        pageResult
                    }
                }
                is AppResult.Success -> {
                    val page = pageResult.data.data
                    allRecords += page
                    if (page.size < pageSize) break
                    offset += pageSize
                }
            }
        }

        return AppResult.Success(allRecords)
    }

    suspend fun findRecords(
        layout: String,
        query: List<Map<String, String>>,
        limit: Int = 100,
    ): AppResult<List<FileMakerRecord>> {
        val body = buildJsonObject {
            put(
                "query",
                buildJsonArray {
                    query.forEach { criteria ->
                        add(buildJsonObject { criteria.forEach { (field, value) -> put(field, value) } })
                    }
                },
            )
            put("limit", limit.toString())
        }

        val result = authorizedRequest<RecordsResponse>(
            method = HttpMethod.Post,
            url = "${config.baseUrl}/layouts/${layout.encodeLayout()}/_find",
            jsonBody = body,
        )

        return when (result) {
            is AppResult.Success -> AppResult.Success(result.data.data)
            is AppResult.Error -> if (result.failure is AppFailure.NotFound) AppResult.Success(emptyList()) else result
        }
    }

    /** Crea un registro (usado por el Push de ventas: Api Facturas / Api DetalleFacturas). */
    suspend fun createRecord(layout: String, fieldData: JsonObject): AppResult<CreateRecordResponse> {
        val body = buildJsonObject { put("fieldData", fieldData) }

        return authorizedRequest(
            method = HttpMethod.Post,
            url = "${config.baseUrl}/layouts/${layout.encodeLayout()}/records",
            jsonBody = body,
        )
    }

    /** Actualiza (PATCH) un registro existente identificado por su `recordId` interno. */
    suspend fun updateRecord(layout: String, recordId: String, fieldData: JsonObject): AppResult<Unit> {
        val body = buildJsonObject { put("fieldData", fieldData) }
        return when (
            val result = authorizedRequest<CreateRecordResponse>(
                method = HttpMethod.Patch,
                url = "${config.baseUrl}/layouts/${layout.encodeLayout()}/records/$recordId",
                jsonBody = body,
            )
        ) {
            is AppResult.Success -> AppResult.Success(Unit)
            is AppResult.Error -> result
        }
    }

    /**
     * Recupera un registro recién creado por su `recordId` interno de FileMaker.
     * Se usa tras crear una Factura para leer el valor definitivo de "IDFactura"
     * (por si el campo es auto-generado/calculado por FileMaker) antes de subir el detalle.
     */
    suspend fun getRecordById(layout: String, recordId: String): AppResult<FileMakerRecord> {
        val result = authorizedRequest<RecordsResponse>(
            method = HttpMethod.Get,
            url = "${config.baseUrl}/layouts/${layout.encodeLayout()}/records/$recordId",
        )
        return when (result) {
            is AppResult.Success -> result.data.data.firstOrNull()
                ?.let { AppResult.Success(it) }
                ?: AppResult.Error(AppFailure.NotFound("Registro $recordId no encontrado en $layout"))
            is AppResult.Error -> result
        }
    }

    /**
     * Ejecuta una petición autenticada contra FileMaker Data API. Si la respuesta trae el
     * código de error 952 (token expirado/ inválido) fuerza un re-login y reintenta UNA vez.
     */
    private suspend inline fun <reified T> authorizedRequest(
        method: HttpMethod,
        url: String,
        jsonBody: JsonObject? = null,
    ): AppResult<T> {
        var forceRefresh = false

        repeat(2) {
            val tokenResult = sessionManager.getValidToken(forceRefresh = forceRefresh)
            if (tokenResult is AppResult.Error) return AppResult.Error(tokenResult.failure)
            val token = (tokenResult as AppResult.Success).data

            val envelope: FileMakerEnvelope<T> = try {
                httpClient.request(url) {
                    this.method = method
                    header("Authorization", "Bearer $token")
                    contentType(ContentType.Application.Json)
                    if (jsonBody != null) setBody(jsonBody.toString())
                }.body()
            } catch (t: Throwable) {
                return AppResult.Error(AppFailure.Network("Fallo al llamar a FileMaker ($url): ${t.message}", t))
            }

            when (envelope.errorCode) {
                FileMakerErrorCodes.OK -> return AppResult.Success(envelope.response as T)
                FileMakerErrorCodes.NO_RECORDS_MATCH_FIND, FileMakerErrorCodes.RECORD_MISSING ->
                    return AppResult.Error(AppFailure.NotFound(envelope.errorMessage ?: "Sin registros"))
                FileMakerErrorCodes.INVALID_TOKEN -> {
                    forceRefresh = true // reintenta el bucle con un token nuevo
                }
                else -> return AppResult.Error(
                    AppFailure.ServerAuth(envelope.errorMessage ?: "Error FileMaker código ${envelope.errorCode}"),
                )
            }
        }

        return AppResult.Error(AppFailure.ServerAuth("No fue posible autenticar contra FileMaker tras reintentar"))
    }

    private fun String.encodeLayout(): String = encodeURLPathPart()
}
