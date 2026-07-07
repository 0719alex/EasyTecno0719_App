package com.easytecno0719.app.presentation.sales.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.easytecno0719.app.domain.model.Product
import com.easytecno0719.app.domain.usecase.SearchProductsUseCase
import com.easytecno0719.app.presentation.components.SearchWithScanField
import org.koin.compose.koinInject

/**
 * Buscador de productos totalmente AISLADO: administra su propio texto de búsqueda y
 * resultados internamente (no depende de ningún ViewModel externo). Cuando el usuario
 * toca un resultado, [onProductSelected] es lo único que se le comunica al exterior
 * (normalmente para abrir [ProductConfigDialog]); el buscador se limpia solo después.
 */
@Composable
fun ProductSearchBar(
    onProductSelected: (Product) -> Unit,
    modifier: Modifier = Modifier,
    searchProductsUseCase: SearchProductsUseCase = koinInject(),
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Product>>(emptyList()) }

    LaunchedEffect(query) {
        results = if (query.isBlank()) emptyList() else searchProductsUseCase(query)
    }

    Column(modifier = modifier) {
        SearchWithScanField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Buscar producto por nombre...",
            onScanClick = { /* TODO: integrar lector de cámara/código de barras */ },
            modifier = Modifier.fillMaxWidth(),
        )

        if (results.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(results, key = { it.ccProducto }) { product ->
                        ProductSearchResultRow(
                            product = product,
                            onClick = {
                                onProductSelected(product)
                                query = ""
                                results = emptyList()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductSearchResultRow(product: Product, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(product.articulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                "Existencia: ${product.existencias.toInt()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Icons.Filled.AddShoppingCart, contentDescription = "Seleccionar", tint = MaterialTheme.colorScheme.primary)
    }
}
