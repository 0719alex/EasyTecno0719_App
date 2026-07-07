package com.easytecno0719.app.presentation.sales.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.easytecno0719.app.domain.model.PriceList
import com.easytecno0719.app.domain.model.PriceSelection
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.model.SeriesLot
import com.easytecno0719.app.domain.repository.ProductRepository
import com.easytecno0719.app.domain.usecase.StockCheckResult
import com.easytecno0719.app.domain.usecase.ValidateStockUseCase
import com.easytecno0719.app.presentation.components.legibleTextFieldColors
import com.easytecno0719.app.presentation.sales.CartLine
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Ventana única de configuración de un producto para la factura: elegir la lista de
 * precio (NPrecio) y el precio (Precio 1-4) dentro de ella, cantidad, y serie/IMEI,
 * con el total recalculado en vivo. Se usa TANTO para agregar un producto nuevo desde
 * el buscador COMO para re-editar una línea que ya está en el carrito — en ese caso
 * [initial] llega con los valores guardados y el diálogo los pre-carga.
 *
 * La existencia SOLO se valida contra el servidor (FileMaker) al presionar "Agregar"/
 * "Guardar cambios" — ver [ValidateStockUseCase]. Mientras el usuario elige precio,
 * cantidad o serie no se dispara ninguna llamada de red.
 */
@Composable
fun ProductConfigDialog(
    product: Product,
    initial: CartLine?,
    onConfirm: (CartLine) -> Unit,
    onDismiss: () -> Unit,
    productRepository: ProductRepository = koinInject(),
    validateStockUseCase: ValidateStockUseCase = koinInject(),
) {
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(true) }
    var priceLists by remember { mutableStateOf<List<PriceList>>(emptyList()) }
    var availableSeries by remember { mutableStateOf<List<SeriesLot>>(emptyList()) }
    var selectedPriceList by remember { mutableStateOf<PriceList?>(initial?.priceList) }
    var seleccionPrecio by remember { mutableStateOf(initial?.seleccionPrecio ?: PriceSelection.PRECIO_1) }
    var cantidadText by remember { mutableStateOf(formatQuantity(initial?.cantidad ?: 1.0)) }
    var imeiSerie by remember { mutableStateOf(initial?.imeiSerie ?: "") }

    // Estado de la validación de existencias "justo a tiempo" (solo se usa al confirmar).
    var isValidatingStock by remember { mutableStateOf(false) }
    var stockErrorMessage by remember { mutableStateOf<String?>(null) }
    var knownStock by remember { mutableStateOf(product.existencias) }

    LaunchedEffect(product.ccProducto) {
        priceLists = productRepository.getPriceLists(product.ccProducto)
        availableSeries = productRepository.getAvailableSeries(product.ccProducto)
        if (selectedPriceList == null) {
            selectedPriceList = priceLists.firstOrNull()
        } else {
            // Re-selecciona la misma lista por nPrecio ahora que ya se cargaron datos frescos.
            selectedPriceList = priceLists.find { it.nPrecio == selectedPriceList?.nPrecio } ?: priceLists.firstOrNull()
        }
        isLoading = false
    }

    val cantidad = cantidadText.toDoubleOrNull() ?: 0.0
    val precioUnidad = selectedPriceList?.priceFor(seleccionPrecio) ?: 0.0
    val total = precioUnidad * cantidad
    val isEditing = initial != null

    fun onConfirmClicked() {
        val list = selectedPriceList ?: return
        scope.launch {
            isValidatingStock = true
            stockErrorMessage = null

            when (val check = validateStockUseCase(product.ccProducto, cantidad, knownStock)) {
                is StockCheckResult.Sufficient -> {
                    knownStock = check.stock
                    isValidatingStock = false
                    onConfirm(
                        CartLine(
                            product = product.copy(existencias = check.stock),
                            priceList = list,
                            seleccionPrecio = seleccionPrecio,
                            cantidad = cantidad,
                            descuentoProducto = initial?.descuentoProducto ?: 0.0,
                            imeiSerie = imeiSerie.trim().ifBlank { null },
                        ),
                    )
                }
                is StockCheckResult.Insufficient -> {
                    knownStock = check.stock
                    isValidatingStock = false
                    stockErrorMessage = if (check.checkedOnline) {
                        "Stock insuficiente. Existencia real en servidor: ${formatQuantity(check.stock)}"
                    } else {
                        "Sin conexión con el servidor. Existencia local insuficiente: ${formatQuantity(check.stock)} disponible(s)."
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(product.articulo, fontWeight = FontWeight.Bold) },
        text = {
            if (isLoading) {
                CircularProgressIndicator()
            } else if (priceLists.isEmpty()) {
                Text(
                    "Este producto no tiene ninguna lista de precios registrada; no se puede facturar.",
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Column(modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                    if (priceLists.size > 1) {
                        Text("Lista de precio", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(priceLists, key = { it.nPrecio }) { list ->
                                FilterChip(
                                    selected = list.nPrecio == selectedPriceList?.nPrecio,
                                    onClick = { selectedPriceList = list },
                                    label = { Text("Lista ${list.nPrecio}") },
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }

                    Text("Precio", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    val currentList = selectedPriceList
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PriceOption(PriceSelection.PRECIO_1, currentList?.precio1 ?: 0.0, seleccionPrecio, Modifier.weight(1f)) { seleccionPrecio = it }
                        PriceOption(PriceSelection.PRECIO_2, currentList?.precio2 ?: 0.0, seleccionPrecio, Modifier.weight(1f)) { seleccionPrecio = it }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PriceOption(PriceSelection.PRECIO_3, currentList?.precio3 ?: 0.0, seleccionPrecio, Modifier.weight(1f)) { seleccionPrecio = it }
                        PriceOption(PriceSelection.PRECIO_4, currentList?.precio4 ?: 0.0, seleccionPrecio, Modifier.weight(1f)) { seleccionPrecio = it }
                    }

                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = cantidadText,
                        onValueChange = { value ->
                            if (value.isEmpty() || value.toDoubleOrNull() != null) {
                                cantidadText = value
                                stockErrorMessage = null
                            }
                        },
                        label = { Text("Cantidad") },
                        singleLine = true,
                        colors = legibleTextFieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Existencia conocida: ${formatQuantity(knownStock)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = imeiSerie,
                        onValueChange = { imeiSerie = it },
                        label = { Text("Serie / IMEI (opcional)") },
                        singleLine = true,
                        colors = legibleTextFieldColors(),
                        trailingIcon = {
                            IconButton(onClick = { /* TODO: integrar lector de cámara */ }) {
                                Icon(Icons.Filled.QrCodeScanner, contentDescription = "Escanear serie")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (availableSeries.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Series disponibles",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(availableSeries, key = { it.serieImei }) { serie ->
                                FilterChip(
                                    selected = imeiSerie == serie.serieImei,
                                    onClick = { imeiSerie = serie.serieImei },
                                    label = { Text(serie.serieImei) },
                                )
                            }
                        }
                    }

                    stockErrorMessage?.let {
                        Spacer(Modifier.height(12.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "L. ${formatMoney(total)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading && !isValidatingStock && selectedPriceList != null && cantidad > 0,
                onClick = ::onConfirmClicked,
            ) {
                if (isValidatingStock) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(if (isEditing) "Guardar cambios" else "Agregar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isValidatingStock) { Text("Cancelar") }
        },
    )
}

@Composable
private fun PriceOption(
    selection: PriceSelection,
    value: Double,
    selected: PriceSelection,
    modifier: Modifier = Modifier,
    onSelected: (PriceSelection) -> Unit,
) {
    val isSelected = selection == selected
    Surface(
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        onClick = { onSelected(selection) },
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                selection.toLabel(),
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "L. ${formatMoney(value)}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun formatQuantity(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()

private fun formatMoney(value: Double): String {
    val cents = kotlin.math.round(value * 100).toLong()
    val sign = if (cents < 0) "-" else ""
    val abs = kotlin.math.abs(cents)
    return "$sign${abs / 100}.${(abs % 100).toString().padStart(2, '0')}"
}
