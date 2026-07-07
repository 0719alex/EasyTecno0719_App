package com.easytecno0719.app.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.model.AppUser
import com.easytecno0719.app.domain.repository.AuthRepository
import com.easytecno0719.app.domain.usecase.LoginUseCase
import com.easytecno0719.app.domain.usecase.RestoreSessionUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val usuario: String = "",
    val contrasena: String = "",
    val isRestoringSession: Boolean = true,
    val isLoading: Boolean = false,
    val loggedInUser: AppUser? = null,
    val errorMessage: String? = null,
)

/**
 * IMPORTANTE: `loggedInUser` se deriva de forma REACTIVA de [AuthRepository.currentUser]
 * (en vez de capturarse una sola vez en el `init`). Koin/Compose reutiliza la misma
 * instancia de este ViewModel mientras la app viva (no se destruye al "navegar" a
 * Main y volver), así que si `loggedInUser` se guardara como un valor fijo, al cerrar
 * sesión y volver a esta pantalla seguiría mostrando al usuario anterior como logueado
 * y la UI rebotaría de inmediato hacia Main ("pestañeo" reportado). Al observar el
 * `StateFlow` de [AuthRepository] directamente, el estado siempre refleja la sesión real.
 */
class LoginViewModel(
    private val loginUseCase: LoginUseCase,
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        authRepository.currentUser
            .onEach { user -> _uiState.update { it.copy(loggedInUser = user) } }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            restoreSessionUseCase()
            _uiState.update { it.copy(isRestoringSession = false) }
        }
    }

    fun onUsuarioChanged(value: String) = _uiState.update { it.copy(usuario = value, errorMessage = null) }
    fun onContrasenaChanged(value: String) = _uiState.update { it.copy(contrasena = value, errorMessage = null) }

    fun login() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = loginUseCase(state.usuario, state.contrasena)) {
                is AppResult.Success -> _uiState.update {
                    // loggedInUser ya se actualiza solo vía el observer de authRepository.currentUser.
                    it.copy(isLoading = false, contrasena = "")
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.failure.message)
                }
            }
        }
    }
}
