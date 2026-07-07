package com.easytecno0719.app.data.repository

import com.easytecno0719.app.core.AppFailure
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.core.security.PasswordHasher
import com.easytecno0719.app.data.local.datasource.AppUserLocalDataSource
import com.easytecno0719.app.data.local.datasource.SessionSettingsDataSource
import com.easytecno0719.app.data.remote.filemaker.FileMakerDataApiClient
import com.easytecno0719.app.data.remote.filemaker.FileMakerLayouts
import com.easytecno0719.app.data.remote.filemaker.mapper.toUserTriple
import com.easytecno0719.app.domain.model.AppUser
import com.easytecno0719.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Estrategia de login "offline-first":
 * 1. Si el usuario ya fue sincronizado alguna vez, se valida contra el hash local
 *    (funciona sin internet).
 * 2. Si no existe localmente (primer uso en este dispositivo) y hay conexión,
 *    se consulta "Api Usuarios" en FileMaker, se valida la contraseña y se
 *    cachea el hash para futuros logins offline.
 */
class AuthRepositoryImpl(
    private val localUsers: AppUserLocalDataSource,
    private val sessionSettings: SessionSettingsDataSource,
    private val salesApiClient: FileMakerDataApiClient,
) : AuthRepository {

    private val _currentUser = MutableStateFlow<AppUser?>(null)
    override val currentUser: StateFlow<AppUser?> = _currentUser.asStateFlow()

    override suspend fun login(usuario: String, contrasena: String): AppResult<AppUser> {
        val cached = localUsers.findByUsername(usuario)
        if (cached != null) {
            val (user, storedHash) = cached
            return if (PasswordHasher.matches(usuario, contrasena, storedHash)) {
                onLoginSuccess(user)
            } else {
                AppResult.Error(AppFailure.Validation("Usuario o contraseña incorrectos"))
            }
        }

        val remoteResult = salesApiClient.findRecords(
            layout = FileMakerLayouts.USUARIOS,
            query = listOf(mapOf("usuario" to usuario)),
            limit = 1,
        )

        return when (remoteResult) {
            is AppResult.Error -> AppResult.Error(
                AppFailure.Network("No se encontró el usuario localmente y no hay conexión con el servidor", remoteResult.failure.cause),
            )
            is AppResult.Success -> {
                val record = remoteResult.data.firstOrNull()
                    ?: return AppResult.Error(AppFailure.Validation("Usuario o contraseña incorrectos"))

                val (remoteUsuario, remoteContrasena, tipoUsuario) = record.toUserTriple()
                if (remoteContrasena != contrasena) {
                    return AppResult.Error(AppFailure.Validation("Usuario o contraseña incorrectos"))
                }

                val hash = PasswordHasher.hash(remoteUsuario, contrasena)
                localUsers.upsert(remoteUsuario, hash, tipoUsuario)
                onLoginSuccess(AppUser(remoteUsuario, tipoUsuario))
            }
        }
    }

    private fun onLoginSuccess(user: AppUser): AppResult<AppUser> {
        _currentUser.value = user
        sessionSettings.setLoggedInUsername(user.usuario)
        return AppResult.Success(user)
    }

    override suspend fun logout() {
        _currentUser.value = null
        sessionSettings.setLoggedInUsername(null)
    }

    override suspend fun restoreSession(): AppUser? {
        val username = sessionSettings.getLoggedInUsername() ?: return null
        val cached = localUsers.findByUsername(username) ?: return null
        _currentUser.value = cached.first
        return cached.first
    }
}
