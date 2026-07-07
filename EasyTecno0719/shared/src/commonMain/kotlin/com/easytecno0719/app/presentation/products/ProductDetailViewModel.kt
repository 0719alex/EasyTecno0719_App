package com.easytecno0719.app.presentation.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easytecno0719.app.domain.model.PriceList
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.model.SeriesLot
import com.easytecno0719.app.domain.usecase.GetProductPricingInfoUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductDetailUiState(
    val isLoading: Boolean = true,
    val product: Product? = null,
    val priceList: PriceList? = null,
    val series: List<SeriesLot> = emptyList(),
)

/** Detalle completo de un producto: info general, lista de precios y series/IMEI disponibles. */
class ProductDetailViewModel(
    private val ccProducto: String,
    private val getProductPricingInfoUseCase: GetProductPricingInfoUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductDetailUiState())
    val uiState: StateFlow<ProductDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val info = getProductPricingInfoUseCase(ccProducto)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    product = info?.product,
                    priceList = info?.priceList,
                    series = info?.availableSeries ?: emptyList(),
                )
            }
        }
    }
}
