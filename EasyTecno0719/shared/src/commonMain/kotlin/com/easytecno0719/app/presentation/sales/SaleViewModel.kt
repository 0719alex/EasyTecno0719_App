package com.easytecno0719.app.presentation.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easytecno0719.app.core.AppResult
import com.easytecno0719.app.domain.model.InvoiceType
import com.easytecno0719.app.domain.model.NewSaleLineRequest
import com.easytecno0719.app.domain.model.NewSaleRequest
import com.easytecno0719.app.domain.model.PaymentMethod
import com.easytecno0719.app.domain.model.PriceList
import com.easytecno0719.app.domain.model.PriceSelection
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.repository.AuthRepository
import com.easytecno0719.app.domain.service.SaleCalculator
import com.easytecno0719.app.domain.usecase.CreateSaleUseCase
import com.easytecno0719.app.domain.usecase.ObservePendingSalesCountUseCase
import com.easytecno0719.app.domain.usecase.SyncCatalogUseCase
import com.easytecno0719.app.domain.usecase.SyncPendingSalesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Línea del carrito. Es el mismo tipo que produce/edita el [com.easytecno0719.app.presentation.sales.components.ProductConfigDialog]. */
data class CartLine(
    val product: Product,
    val priceList: PriceList?,
    val seleccionPrecio: PriceSelection,
    val cantidad: Double,
    val descuentoProducto: Double = 0.0,
    val imeiSerie: String? = null,
) {
    fun lineResult(calculator: SaleCalculator): SaleCalculator.LineResult = calculator.calculateLine(
        SaleCalculator.LineInput(
            product = product,
            priceList = priceList,
            seleccionPrecio = seleccionPrecio,
            cantidad = cantidad,
            descuentoProducto = descuentoProducto,
            exentoGrabado = "GRABADO",
        ),
    )

    fun total(calculator: SaleCalculator): Double = lineResult(calculator).totalLinea
}

data class SaleUiState(
    val cart: List<CartLine> = emptyList(),
    val subtotal: Double = 0.0,
    val impuestos: Double = 0.0,
    val total: Double = 0.0,
    val idCliente: String = "CF",
    val nombreCliente: String = "",
    val vendedor: String = "",
    val tipo: InvoiceType = InvoiceType.ORIGINAL,
    val metodoPago: PaymentMethod = PaymentMethod.EFECTIVO,
    val pendingSyncCount: Long = 0,
    val isSaving: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSaleMessage: String? = null,
    val errorMessage: String? = null,
)

/**
 * Orquesta el flujo completo del módulo de ventas: gestión del carrito (agregar/editar/
 * quitar líneas configuradas desde [com.easytecno0719.app.presentation.sales.components.ProductConfigDialog]),
 * cálculo de totales en vivo y guardado transaccional (delegado en [CreateSaleUseCase]),
 * todo sin requerir conexión. La búsqueda de productos NO vive aquí: es un componente
 * aislado ([com.easytecno0719.app.presentation.sales.components.ProductSearchBar]) que
 * solo necesita el callback [addCartLine]/abrir el diálogo de configuración.
 */
class SaleViewModel(
    private val createSaleUseCase: CreateSaleUseCase,
    private val syncPendingSalesUseCase: SyncPendingSalesUseCase,
    private val syncCatalogUseCase: SyncCatalogUseCase,
    observePendingSalesCountUseCase: ObservePendingSalesCountUseCase,
    private val authRepository: AuthRepository,
    private val saleCalculator: SaleCalculator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SaleUiState())
    val uiState: StateFlow<SaleUiState> = _uiState.asStateFlow()

    init {
        observePendingSalesCountUseCase()
            .onEach { count -> _uiState.update { it.copy(pendingSyncCount = count) } }
            .launchIn(viewModelScope)

        // Reactivo: si se cierra sesión y entra otro usuario, el vendedor se actualiza solo.
        authRepository.currentUser
            .onEach { user -> _uiState.update { it.copy(vendedor = user?.usuario ?: "") } }
            .launchIn(viewModelScope)
    }

    /** Agrega una línea nueva al carrito (usado cuando el diálogo se abrió desde la búsqueda). */
    fun addCartLine(line: CartLine) {
        _uiState.update { state -> state.copy(cart = state.cart + line).recalculated() }
    }

    /** Reemplaza una línea existente (usado cuando se re-edita un producto ya agregado). */
    fun updateCartLine(index: Int, line: CartLine) {
        _uiState.update { state ->
            val updated = state.cart.toMutableList()
            if (index in updated.indices) updated[index] = line
            state.copy(cart = updated).recalculated()
        }
    }

    fun removeLine(index: Int) {
        _uiState.update { state ->
            val updated = state.cart.toMutableList().also { if (index in it.indices) it.removeAt(index) }
            state.copy(cart = updated).recalculated()
        }
    }

    fun clearCart() {
        _uiState.update { it.copy(cart = emptyList(), subtotal = 0.0, impuestos = 0.0, total = 0.0) }
    }

    fun onClientChanged(idCliente: String, nombreCliente: String) {
        _uiState.update { it.copy(idCliente = idCliente, nombreCliente = nombreCliente) }
    }

    fun onTipoChanged(tipo: InvoiceType) {
        _uiState.update { it.copy(tipo = tipo) }
    }

    fun onMetodoPagoChanged(metodo: PaymentMethod) {
        _uiState.update { it.copy(metodoPago = metodo) }
    }

    fun lineTotal(line: CartLine): Double = line.total(saleCalculator)

    fun confirmSale() {
        val state = _uiState.value
        if (state.cart.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Agrega al menos un producto a la venta") }
            return
        }

        val vendedor = state.vendedor.ifBlank { "N/D" }
        val request = NewSaleRequest(
            idCliente = state.idCliente,
            nombreCliente = state.nombreCliente.ifBlank { "Consumidor Final" },
            tipo = state.tipo,
            vendedor = vendedor,
            cajero = vendedor,
            metodoPago = state.metodoPago,
            lines = state.cart.map { line ->
                NewSaleLineRequest(
                    product = line.product,
                    nPrecio = line.priceList?.nPrecio ?: "1",
                    seleccionPrecio = line.seleccionPrecio,
                    cantidad = line.cantidad,
                    descuentoProducto = line.descuentoProducto,
                    imeiSerie = line.imeiSerie,
                )
            },
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            when (val result = createSaleUseCase(request)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isSaving = false,
                        cart = emptyList(),
                        subtotal = 0.0,
                        impuestos = 0.0,
                        total = 0.0,
                        idCliente = "CF",
                        nombreCliente = "",
                        lastSaleMessage = "Venta guardada localmente (pendiente de sincronizar)",
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isSaving = false, errorMessage = result.failure.message)
                }
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, errorMessage = null) }
            val pushResult = syncPendingSalesUseCase()
            val pullResult = syncCatalogUseCase()
            val error = (pushResult as? AppResult.Error)?.failure ?: (pullResult as? AppResult.Error)?.failure
            _uiState.update {
                it.copy(isSyncing = false, errorMessage = error?.message, lastSaleMessage = if (error == null) "Sincronización completada" else null)
            }
        }
    }

    private fun SaleUiState.recalculated(): SaleUiState {
        val results = cart.map { it.lineResult(saleCalculator) }
        val totals = saleCalculator.calculateTotals(results)
        return copy(subtotal = totals.subtotal, impuestos = totals.impuestos, total = totals.total)
    }
}
