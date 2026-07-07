package com.easytecno0719.app.domain.usecase

import com.easytecno0719.app.core.AppFailure
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.model.AppUser
import com.easytecno0719.app.domain.repository.AuthRepository

class LoginUseCase(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(usuario: String, contrasena: String): AppResult<AppUser> {
        if (usuario.isBlank() || contrasena.isBlank()) {
            return AppResult.Error(AppFailure.Validation("Usuario y contraseña son obligatorios"))
        }
        return authRepository.login(usuario.trim(), contrasena)
    }
}

class LogoutUseCase(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke() = authRepository.logout()
}

class RestoreSessionUseCase(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(): AppUser? = authRepository.restoreSession()
}
