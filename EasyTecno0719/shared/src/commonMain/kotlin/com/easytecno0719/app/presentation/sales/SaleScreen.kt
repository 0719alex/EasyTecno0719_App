package com.easytecno0719.app.presentation.sales

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.easytecno0719.app.core.time.currentTimeMillis
import com.easytecno0719.app.core.time.formatHumanDate
import com.easytecno0719.app.domain.model.Client
import com.easytecno0719.app.domain.model.InvoiceType
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.repository.ClientRepository
import com.easytecno0719.app.presentation.components.legibleTextFieldColors
import com.easytecno0719.app.presentation.sales.components.ProductConfigDialog
import com.easytecno0719.app.presentation.sales.components.ProductSearchBar
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SaleScreen(
    onBack: () -> Unit,
    viewModel: SaleViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    var showClientPicker by remember { mutableStateOf(false) }

    // Estado del diálogo de configuración de producto: null = cerrado.
    // `editingIndex` = null significa "agregar nuevo"; si no es null, se está re-editando
    // esa posición del carrito (el diálogo se pre-carga con `CartLine` guardada).
    var configTarget by remember { mutableStateOf<ProductConfigTarget?>(null) }

    if (showClientPicker) {
        ClientPickerDialog(
            onDismiss = { showClientPicker = false },
            onClientSelected = { idCliente, nombre ->
                viewModel.onClientChanged(idCliente, nombre)
                showClientPicker = false
            },
        )
    }

    configTarget?.let { target ->
        ProductConfigDialog(
            product = target.product,
            initial = target.editingIndex?.let { state.cart.getOrNull(it) },
            onConfirm = { updatedLine ->
                if (target.editingIndex != null) {
                    viewModel.updateCartLine(target.editingIndex, updatedLine)
                } else {
                    viewModel.addCartLine(updatedLine)
                }
                configTarget = null
            },
            onDismiss = { configTarget = null },
        )
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("EASY POS", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        formatHumanDate(currentTimeMillis()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = viewModel::clearCart, enabled = state.cart.isNotEmpty()) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Vaciar carrito",
                        tint = if (state.cart.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(20.dp),
                ) {
                    state.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                    }
                    state.lastSaleMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Total a Cobrar",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "L. ${state.total.formatMoney()}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Button(
                            onClick = viewModel::confirmSale,
                            enabled = !state.isSaving && state.cart.isNotEmpty(),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.isSaving) "Guardando..." else "Guardar")
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            ClientSelectorRow(
                nombreCliente = state.nombreCliente.ifBlank { "Tocar para seleccionar cliente" },
                onClick = { showClientPicker = true },
            )

            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                VendorBadge(state.vendedor)
                TipoToggle(tipo = state.tipo, onTipoChanged = viewModel::onTipoChanged)
            }

            Spacer(Modifier.height(16.dp))

            // Buscador AISLADO: no conoce el carrito ni el ViewModel; solo avisa qué producto
            // se eligió para que se abra el diálogo de configuración (agregar = editingIndex null).
            ProductSearchBar(
                onProductSelected = { product ->
                    configTarget = ProductConfigTarget(editingIndex = null, product = product)
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(16.dp))

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (state.cart.isEmpty()) {
                    EmptyCartHint(modifier = Modifier.fillMaxSize())
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(state.cart) { index, line ->
                            CartLineRow(
                                line = line,
                                total = viewModel.lineTotal(line),
                                onClick = { configTarget = ProductConfigTarget(editingIndex = index, product = line.product) },
                                onRemove = { viewModel.removeLine(index) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Producto que se está agregando (editingIndex == null) o re-editando (editingIndex = posición en el carrito). */
private data class ProductConfigTarget(val editingIndex: Int?, val product: Product)

@Composable
private fun ClientSelectorRow(nombreCliente: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Cliente", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                Text(nombreCliente, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun VendorBadge(vendedor: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(vendedor.ifBlank { "Vendedor" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TipoToggle(tipo: InvoiceType, onTipoChanged: (InvoiceType) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TipoButton("Factura", selected = tipo == InvoiceType.ORIGINAL, onClick = { onTipoChanged(InvoiceType.ORIGINAL) })
        TipoButton("Pedido", selected = tipo == InvoiceType.ALBARAN, onClick = { onTipoChanged(InvoiceType.ALBARAN) })
    }
}

@Composable
private fun TipoButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        onClick = onClick,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun EmptyCartHint(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = CircleShape) {
                Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.AddShoppingCart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Tu carrito está listo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Busca un producto arriba para comenzar",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Tarjeta simplificada: nombre, total de la línea y botón de eliminar. Tocar la tarjeta re-abre la configuración. */
@Composable
private fun CartLineRow(line: CartLine, total: Double, onClick: () -> Unit, onRemove: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(line.product.articulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    "L. ${total.formatMoney()}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Close, contentDescription = "Quitar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ClientPickerDialog(
    onDismiss: () -> Unit,
    onClientSelected: (idCliente: String, nombre: String) -> Unit,
) {
    val clientRepository = koinInject<ClientRepository>()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Client>>(emptyList()) }

    LaunchedEffect(query) {
        results = if (query.isBlank()) emptyList() else clientRepository.search(query)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seleccionar cliente") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar cliente...") },
                    singleLine = true,
                    colors = legibleTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    onClick = { onClientSelected("CF", "Consumidor Final") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Consumidor Final", modifier = Modifier.padding(14.dp))
                }
                Spacer(Modifier.height(8.dp))

                LazyColumn(modifier = Modifier.height(240.dp)) {
                    items(results, key = { it.idCliente }) { client ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            onClick = { onClientSelected(client.idCliente, client.nombre) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(client.nombre, fontWeight = FontWeight.Medium)
                                Text(client.idCliente, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (query.isNotBlank() && results.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                onClick = { onClientSelected(query.trim().uppercase().replace(" ", "_"), query.trim()) },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            ) {
                                Text("Usar \"$query\" como cliente nuevo", modifier = Modifier.padding(14.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Text("Cerrar")
            }
        },
    )
}

private fun Double.formatMoney(): String {
    val cents = kotlin.math.round(this * 100).toLong()
    val sign = if (cents < 0) "-" else ""
    val abs = kotlin.math.abs(cents)
    return "$sign${abs / 100}.${(abs % 100).toString().padStart(2, '0')}"
}
