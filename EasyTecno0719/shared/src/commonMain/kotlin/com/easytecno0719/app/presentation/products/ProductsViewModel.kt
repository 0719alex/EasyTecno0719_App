package com.easytecno0719.app.presentation.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.repository.ProductRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

enum class ProductStatusFilter(val label: String) {
    TODOS("Todos"), ACTIVOS("Activos"), INACTIVOS("Inactivos")
}

private val INACTIVE_KEYWORDS = listOf("inactivo", "descontinuado", "baja", "eliminado")

data class ProductsUiState(
    val allProducts: List<Product> = emptyList(),
    val query: String = "",
    val statusFilter: ProductStatusFilter = ProductStatusFilter.TODOS,
    val isLoading: Boolean = true,
) {
    val filteredProducts: List<Product>
        get() = allProducts
            .filter { product ->
                when (statusFilter) {
                    ProductStatusFilter.TODOS -> true
                    ProductStatusFilter.ACTIVOS -> !product.isInactive()
                    ProductStatusFilter.INACTIVOS -> product.isInactive()
                }
            }
            .filter { product ->
                query.isBlank() ||
                    product.articulo.contains(query, ignoreCase = true) ||
                    product.ccProducto.contains(query, ignoreCase = true) ||
                    product.barcodes.any { code -> code.contains(query, ignoreCase = true) }
            }

    private fun Product.isInactive(): Boolean {
        val estado = estadoArticulo?.lowercase() ?: return false
        return INACTIVE_KEYWORDS.any { estado.contains(it) }
    }
}

/**
 * Muestra el catálogo completo tal como quedó guardado localmente tras el último Pull.
 * Al observar directamente [ProductRepository.observeAll] (Flow reactivo sobre SQLDelight),
 * la lista se actualiza sola apenas termina una sincronización, sin necesidad de refrescar.
 */
class ProductsViewModel(
    productRepository: ProductRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _statusFilter = MutableStateFlow(ProductStatusFilter.TODOS)
    private val _uiState = MutableStateFlow(ProductsUiState())
    val uiState: StateFlow<ProductsUiState> = _uiState.asStateFlow()

    init {
        combine(productRepository.observeAll(), _query, _statusFilter) { products, query, filter ->
            ProductsUiState(
                allProducts = products,
                query = query,
                statusFilter = filter,
                isLoading = false,
            )
        }.onEach { _uiState.value = it }.launchIn(viewModelScope)
    }

    fun onQueryChanged(value: String) {
        viewModelScope.launch { _query.value = value }
    }

    fun onStatusFilterChanged(filter: ProductStatusFilter) {
        viewModelScope.launch { _statusFilter.value = filter }
    }
}
