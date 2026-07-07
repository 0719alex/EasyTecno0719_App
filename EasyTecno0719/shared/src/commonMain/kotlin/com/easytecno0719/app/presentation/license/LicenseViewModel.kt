package com.easytecno0719.app.presentation.license

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.data.local.datasource.SessionSettingsDataSource
import com.easytecno0719.app.domain.usecase.ValidateLicenseUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LicenseUiState(
    val checkingExistingLicense: Boolean = true,
    val alreadyValidated: Boolean = false,
    val serialInput: String = "",
    val isValidating: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * La licencia solo se solicita una vez: al arrancar se consulta [ValidateLicenseUseCase.isAlreadyValidated];
 * si ya fue validada antes, la UI navega directo al login sin volver a mostrar esta pantalla.
 */
class LicenseViewModel(
    private val validateLicenseUseCase: ValidateLicenseUseCase,
    private val sessionSettings: SessionSettingsDataSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LicenseUiState())
    val uiState: StateFlow<LicenseUiState> = _uiState.asStateFlow()

    init {
        checkExistingLicense()
    }

    private fun checkExistingLicense() {
        viewModelScope.launch {
            val alreadyValidated = validateLicenseUseCase.isAlreadyValidated()
            _uiState.update { it.copy(checkingExistingLicense = false, alreadyValidated = alreadyValidated) }
        }
    }

    fun onSerialChanged(value: String) {
        _uiState.update { it.copy(serialInput = value, errorMessage = null) }
    }

    fun activate(onSuccess: () -> Unit) {
        val serial = _uiState.value.serialInput.trim()
        if (serial.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Ingresa el serial de licencia") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isValidating = true, errorMessage = null) }
            val deviceId = sessionSettings.getOrCreateDeviceId()

            when (val result = validateLicenseUseCase(serial, deviceId)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isValidating = false, alreadyValidated = true) }
                    onSuccess()
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isValidating = false, errorMessage = result.failure.message)
                }
            }
        }
    }
}
