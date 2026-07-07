package com.easytecno0719.app.core

/**
 * Envoltorio de resultado usado en toda la capa de dominio para evitar excepciones
 * "silenciosas" y forzar el manejo explícito de errores en la UI (MVVM + StateFlow).
 */
sealed class AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>()
    data class Error(val failure: AppFailure) : AppResult<Nothing>()

    inline fun onSuccess(action: (T) -> Unit): AppResult<T> {
        if (this is Success) action(data)
        return this
    }

    inline fun onError(action: (AppFailure) -> Unit): AppResult<T> {
        if (this is Error) action(failure)
        return this
    }

    fun getOrNull(): T? = (this as? Success)?.data
}

/**
 * Catálogo cerrado de fallos de negocio/infra. Permite a la capa de presentación
 * decidir cómo reaccionar (reintentar, pedir login, mostrar offline, etc.) sin
 * acoplarse a excepciones concretas de Ktor/SQLDelight.
 */
sealed class AppFailure(val message: String, val cause: Throwable? = null) {
    data class Network(val reason: String, val throwable: Throwable? = null) :
        AppFailure("Error de red: $reason", throwable)

    data class ServerAuth(val reason: String) :
        AppFailure("Error de autenticación con el servidor: $reason")

    data class Validation(val reason: String) :
        AppFailure("Validación fallida: $reason")

    data class NotFound(val reason: String) :
        AppFailure("No encontrado: $reason")

    data class Database(val reason: String, val throwable: Throwable? = null) :
        AppFailure("Error de base de datos local: $reason", throwable)

    data class LicenseInvalid(val reason: String) :
        AppFailure("Licencia inválida: $reason")

    data class Unknown(val throwable: Throwable) :
        AppFailure("Error inesperado: ${throwable.message}", throwable)
}

inline fun <T> runCatchingAppResult(mapError: (Throwable) -> AppFailure = { AppFailure.Unknown(it) }, block: () -> T): AppResult<T> {
    return try {
        AppResult.Success(block())
    } catch (t: Throwable) {
        AppResult.Error(mapError(t))
    }
}
