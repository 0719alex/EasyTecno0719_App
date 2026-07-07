package com.easytecno0719.app.data.remote

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import java.security.cert.X509Certificate
import javax.net.ssl.X509TrustManager

/**
 * Trust manager permisivo usado SOLO cuando `allowInsecureSsl = true` (certificados
 * autofirmados de FileMaker Server/Claris en entornos de prueba). No usar en producción
 * contra un servidor con certificado válido.
 */
private object InsecureTrustManager : X509TrustManager {
    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
    override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
}

actual fun createPlatformHttpClientEngine(allowInsecureSsl: Boolean): HttpClientEngine = CIO.create {
    if (allowInsecureSsl) {
        https {
            trustManager = InsecureTrustManager
        }
    }
}
