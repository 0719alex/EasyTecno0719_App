package com.easytecno0719.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.model.AppUser
import com.easytecno0719.app.domain.repository.AuthRepository
import com.easytecno0719.app.domain.repository.ClientRepository
import com.easytecno0719.app.domain.repository.ProductRepository
import com.easytecno0719.app.domain.repository.SaleRepository
import com.easytecno0719.app.domain.sync.SyncEngineState
import com.easytecno0719.app.domain.sync.SyncManager
import com.easytecno0719.app.domain.usecase.SyncCatalogUseCase
import com.easytecno0719.app.domain.usecase.SyncPendingSalesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val currentUser: AppUser? = null,
    val productCount: Int = 0,
    val clientCount: Int = 0,
    val pendingSalesCount: Long = 0,
    val catalogSyncState: SyncEngineState = SyncEngineState.Idle,
    val salesSyncState: SyncEngineState = SyncEngineState.Idle,
    val lastMessage: String? = null,
    val lastMessageIsError: Boolean = false,
) {
    val isSyncing: Boolean
        get() = catalogSyncState is SyncEngineState.Running || salesSyncState is SyncEngineState.Running
}

class DashboardViewModel(
    private val authRepository: AuthRepository,
    private val productRepository: ProductRepository,
    private val clientRepository: ClientRepository,
    private val saleRepository: SaleRepository,
    private val syncManager: SyncManager,
    private val syncCatalogUseCase: SyncCatalogUseCase,
    private val syncPendingSalesUseCase: SyncPendingSalesUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(currentUser = authRepository.currentUser.value))
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        combine(
            productRepository.observeAll(),
            clientRepository.observeAll(),
            saleRepository.observePendingCount(),
        ) { products, clients, pending ->
            Triple(products.size, clients.size, pending)
        }.onEach { (products, clients, pending) ->
            _uiState.update { it.copy(productCount = products, clientCount = clients, pendingSalesCount = pending) }
        }.launchIn(viewModelScope)

        syncManager.catalogState.onEach { state ->
            _uiState.update { it.copy(catalogSyncState = state) }
        }.launchIn(viewModelScope)

        syncManager.salesState.onEach { state ->
            _uiState.update { it.copy(salesSyncState = state) }
        }.launchIn(viewModelScope)

        authRepository.currentUser.onEach { user ->
            _uiState.update { it.copy(currentUser = user) }
        }.launchIn(viewModelScope)
    }

    fun syncCatalog() {
        viewModelScope.launch {
            when (val result = syncCatalogUseCase()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        lastMessage = "Catálogo sincronizado: ${result.data.itemsProcessed} registro(s) en ${result.data.durationMillis} ms",
                        lastMessageIsError = false,
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(lastMessage = result.failure.message, lastMessageIsError = true)
                }
            }
        }
    }

    fun syncPendingSales() {
        viewModelScope.launch {
            when (val result = syncPendingSalesUseCase()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        lastMessage = "Ventas sincronizadas: ${result.data.itemsProcessed} exitosa(s), ${result.data.itemsFailed} fallida(s)",
                        lastMessageIsError = result.data.itemsFailed > 0,
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(lastMessage = result.failure.message, lastMessageIsError = true)
                }
            }
        }
    }
}
