package com.easytecno0719.app.data.sync

import com.easytecno0719.app.core.AppResult
import kotlinx.coroutines.delay

/**
 * Política de reintentos con backoff exponencial usada por el motor de sincronización
 * al hablar con FileMaker Data API (la red móvil/Wi-Fi de un punto de venta es inestable).
 */
object RetryPolicy {
    suspend fun <T> withRetry(
        maxAttempts: Int = 3,
        initialDelayMillis: Long = 1_000,
        maxDelayMillis: Long = 8_000,
        factor: Double = 2.0,
        shouldRetry: (AppResult.Error) -> Boolean = { true },
        block: suspend (attempt: Int) -> AppResult<T>,
    ): AppResult<T> {
        var currentDelay = initialDelayMillis
        var lastError: AppResult.Error? = null

        for (attempt in 1..maxAttempts) {
            when (val result = block(attempt)) {
                is AppResult.Success -> return result
                is AppResult.Error -> {
                    lastError = result
                    if (attempt == maxAttempts || !shouldRetry(result)) return result
                    delay(currentDelay)
                    currentDelay = (currentDelay * factor).toLong().coerceAtMost(maxDelayMillis)
                }
            }
        }

        return lastError ?: AppResult.Error(com.easytecno0719.app.core.AppFailure.Unknown(IllegalStateException("Sin intentos")))
    }
}
