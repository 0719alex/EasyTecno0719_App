package com.easytecno0719.app.data.remote

import io.ktor.client.engine.HttpClientEngine

/**
 * Cada plataforma construye su propio [HttpClientEngine] (OkHttp en Android, CIO en Desktop).
 *
 * [allowInsecureSsl] permite confiar en certificados TLS autofirmados/de prueba (como los que
 * trae FileMaker Server/Claris por defecto) y omitir la verificación de hostname, necesario
 * cuando se conecta por IP directa en lugar de un dominio con certificado válido.
 * Ver [com.easytecno0719.app.data.remote.filemaker.FileMakerEnvironment.ALLOW_INSECURE_SSL].
 */
expect fun createPlatformHttpClientEngine(allowInsecureSsl: Boolean): HttpClientEngine
