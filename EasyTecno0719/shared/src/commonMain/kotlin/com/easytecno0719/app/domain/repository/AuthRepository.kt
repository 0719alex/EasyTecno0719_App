package com.easytecno0719.app.domain.repository

import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.model.AppUser
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val currentUser: StateFlow<AppUser?>

    /**
     * Valida credenciales primero contra la caché local (permite operar sin internet);
     * si el usuario no existe localmente y hay conexión, intenta contra FileMaker
     * ("Api Usuarios") y cachea el resultado (hash) para futuros logins offline.
     */
    suspend fun login(usuario: String, contrasena: String): AppResult<AppUser>
    suspend fun logout()
    suspend fun restoreSession(): AppUser?
}
