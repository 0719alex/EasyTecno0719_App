package com.easytecno0719.app.data.remote

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLContext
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

actual fun createPlatformHttpClientEngine(allowInsecureSsl: Boolean): HttpClientEngine = OkHttp.create {
    if (allowInsecureSsl) {
        config {
            val sslContext = SSLContext.getInstance("TLS").apply {
                init(null, arrayOf(InsecureTrustManager), SecureRandom())
            }
            sslSocketFactory(sslContext.socketFactory, InsecureTrustManager)
            hostnameVerifier(HostnameVerifier { _, _ -> true })
        }
    }
}
