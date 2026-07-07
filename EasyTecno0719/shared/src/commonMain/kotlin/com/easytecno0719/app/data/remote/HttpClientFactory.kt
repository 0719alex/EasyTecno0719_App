package com.easytecno0719.app.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

object HttpClientFactory {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    /**
     * @param allowInsecureSsl ver [com.easytecno0719.app.data.remote.filemaker.FileMakerEnvironment.ALLOW_INSECURE_SSL].
     * Necesario mientras FileMaker Server use un certificado autofirmado/de prueba.
     */
    fun create(allowInsecureSsl: Boolean = false, enableLogging: Boolean = true): HttpClient =
        HttpClient(createPlatformHttpClientEngine(allowInsecureSsl)) {
            expectSuccess = false

            install(ContentNegotiation) {
                json(json)
            }

            install(HttpTimeout) {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 15_000
                socketTimeoutMillis = 30_000
            }

            if (enableLogging) {
                install(Logging) {
                    level = LogLevel.INFO
                }
            }
        }
}
