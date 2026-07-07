package com.easytecno0719.app.presentation.invoices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.model.SaleHeader
import com.easytecno0719.app.domain.model.SyncStatus
import com.easytecno0719.app.domain.repository.SaleRepository
import com.easytecno0719.app.domain.usecase.SyncPendingSalesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InvoicesUiState(
    val sales: List<SaleHeader> = emptyList(),
    val statusFilter: SyncStatus? = null,
    val isLoading: Boolean = true,
    val isRetrying: Boolean = false,
    val errorMessage: String? = null,
) {
    val filteredSales: List<SaleHeader>
        get() = statusFilter?.let { filter -> sales.filter { it.syncStatus == filter } } ?: sales
}

/** Historial de ventas locales (facturas), con su estado de sincronización visible. */
class InvoicesViewModel(
    private val saleRepository: SaleRepository,
    private val syncPendingSalesUseCase: SyncPendingSalesUseCase,
) : ViewModel() {

    private val _statusFilter = MutableStateFlow<SyncStatus?>(null)
    private val _uiState = MutableStateFlow(InvoicesUiState())
    val uiState: StateFlow<InvoicesUiState> = _uiState.asStateFlow()

    init {
        saleRepository.observeSales()
            .onEach { sales -> _uiState.update { it.copy(sales = sales, isLoading = false) } }
            .launchIn(viewModelScope)
    }

    fun setStatusFilter(status: SyncStatus?) {
        _uiState.update { it.copy(statusFilter = status) }
    }

    /** Reintenta la sincronización (útil para ventas en estado FAILED). */
    fun retrySync() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRetrying = true, errorMessage = null) }
            when (val result = syncPendingSalesUseCase()) {
                is AppResult.Success -> _uiState.update { it.copy(isRetrying = false) }
                is AppResult.Error -> _uiState.update { it.copy(isRetrying = false, errorMessage = result.failure.message) }
            }
        }
    }
}
