package com.easytecno0719.app.data.remote.filemaker

import com.easytecno0719.app.core.AppFailure
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.core.time.currentTimeMillis
import com.easytecno0719.app.data.local.datasource.SessionSettingsDataSource
import com.easytecno0719.app.data.remote.filemaker.dto.FileMakerEnvelope
import com.easytecno0719.app.data.remote.filemaker.dto.SessionResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.basicAuth
import io.ktor.client.request.delete
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Administra el ciclo de vida del token de sesión de FileMaker Data API para
 * UNA base de datos (`FileMakerDatabaseConfig`).
 *
 * Responsabilidades:
 *  - Login inicial (POST /sessions con Basic Auth).
 *  - Cachear el token localmente (evita loguearse en cada request).
 *  - Renovar automáticamente cuando el token expira (FileMaker cierra la sesión
 *    tras ~15 min de inactividad, código de error 952) o cuando se cumple el
 *    tiempo estimado de expiración.
 *  - Concurrencia segura: si varias corrutinas piden el token al mismo tiempo,
 *    solo una dispara el login (Mutex), las demás reciben el resultado ya listo.
 */
class FileMakerSessionManager(
    private val httpClient: HttpClient,
    private val config: FileMakerDatabaseConfig,
    private val sessionSettings: SessionSettingsDataSource,
) {
    private val mutex = Mutex()

    /** FileMaker cierra la sesión tras 15 min de inactividad; renovamos algo antes por seguridad. */
    private val tokenTtlMillis = 12 * 60 * 1000L

    suspend fun getValidToken(forceRefresh: Boolean = false): AppResult<String> = mutex.withLock {
        val cachedToken = sessionSettings.getFileMakerToken(config.database)
        val issuedAt = sessionSettings.getFileMakerTokenIssuedAt(config.database)
        val isExpired = currentTimeMillis() - issuedAt > tokenTtlMillis

        if (!forceRefresh && cachedToken != null && !isExpired) {
            return@withLock AppResult.Success(cachedToken)
        }

        login()
    }

    /** Fuerza un nuevo login descartando el token cacheado; usado tras un 952 (token inválido). */
    suspend fun invalidateAndRelogin(): AppResult<String> = mutex.withLock {
        sessionSettings.clearFileMakerToken(config.database)
        login()
    }

    private suspend fun login(): AppResult<String> {
        return try {
            val response: HttpResponse = httpClient.post("${config.baseUrl}/sessions") {
                basicAuth(config.username, config.password)
                contentType(ContentType.Application.Json)
                setBody("{}")
            }

            val envelope = response.body<FileMakerEnvelope<SessionResponse>>()
            val token = envelope.response?.token

            when {
                response.status == HttpStatusCode.OK && token != null -> {
                    sessionSettings.saveFileMakerToken(config.database, token, currentTimeMillis())
                    AppResult.Success(token)
                }
                else -> AppResult.Error(
                    AppFailure.ServerAuth(
                        envelope.errorMessage ?: "No fue posible iniciar sesión en FileMaker (${config.database})",
                    ),
                )
            }
        } catch (t: Throwable) {
            AppResult.Error(AppFailure.Network("login FileMaker(${config.database}): ${t.message}", t))
        }
    }

    suspend fun logout() {
        val token = sessionSettings.getFileMakerToken(config.database) ?: return
        runCatching {
            httpClient.delete("${config.baseUrl}/sessions/$token") {
                header("Content-Type", "application/json")
            }
        }
        sessionSettings.clearFileMakerToken(config.database)
    }
}
