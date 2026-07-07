package com.easytecno0719.app.presentation.clients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easytecno0719.app.domain.model.Client
import com.easytecno0719.app.domain.repository.ClientRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class ClientsUiState(
    val allClients: List<Client> = emptyList(),
    val query: String = "",
    val isLoading: Boolean = true,
) {
    val filteredClients: List<Client>
        get() = if (query.isBlank()) {
            allClients
        } else {
            allClients.filter {
                it.nombre.contains(query, ignoreCase = true) || it.idCliente.contains(query, ignoreCase = true)
            }
        }
}

/**
 * Lista de clientes local. Se alimenta de los clientes vistos en facturas sincronizadas
 * y de los que se registran "al vuelo" al facturar (ver [ClientRepository.upsertLocal]).
 */
class ClientsViewModel(
    clientRepository: ClientRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _uiState = MutableStateFlow(ClientsUiState())
    val uiState: StateFlow<ClientsUiState> = _uiState.asStateFlow()

    init {
        combine(clientRepository.observeAll(), _query) { clients, query ->
            ClientsUiState(allClients = clients, query = query, isLoading = false)
        }.onEach { _uiState.value = it }.launchIn(viewModelScope)
    }

    fun onQueryChanged(value: String) {
        viewModelScope.launch { _query.value = value }
    }
}
