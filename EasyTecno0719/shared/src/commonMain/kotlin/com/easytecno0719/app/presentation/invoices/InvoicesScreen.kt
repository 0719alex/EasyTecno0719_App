package com.easytecno0719.app.presentation.invoices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.easytecno0719.app.domain.model.SaleHeader
import com.easytecno0719.app.domain.model.SyncStatus
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun InvoicesScreen(
    viewModel: InvoicesViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Facturas", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${state.sales.size} venta(s) registradas localmente",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = viewModel::retrySync, enabled = !state.isRetrying) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(if (state.isRetrying) "Sincronizando..." else "Reintentar pendientes")
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusFilterChip("Todas", null, state.statusFilter, viewModel::setStatusFilter)
            StatusFilterChip("Pendientes", SyncStatus.PENDING, state.statusFilter, viewModel::setStatusFilter)
            StatusFilterChip("Sincronizadas", SyncStatus.SYNCED, state.statusFilter, viewModel::setStatusFilter)
            StatusFilterChip("Fallidas", SyncStatus.FAILED, state.statusFilter, viewModel::setStatusFilter)
        }

        state.errorMessage?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.filteredSales.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                        Spacer(Modifier.height(12.dp))
                        Text("No hay facturas para mostrar", style = MaterialTheme.typography.titleMedium)
                    }
                }
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.filteredSales, key = { it.localId }) { sale -> InvoiceRow(sale) }
                }
            }
        }
    }
}

@Composable
private fun StatusFilterChip(
    label: String,
    status: SyncStatus?,
    selectedStatus: SyncStatus?,
    onSelected: (SyncStatus?) -> Unit,
) {
    FilterChip(
        selected = status == selectedStatus,
        onClick = { onSelected(status) },
        label = { Text(label) },
    )
}

@Composable
private fun InvoiceRow(sale: SaleHeader) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(sale.nombreCliente, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    "${sale.tipo.label} · ${sale.metodoPago.label} · ${sale.details.size} línea(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                sale.idFacturaRemote?.let {
                    Text("Factura FM: $it", style = MaterialTheme.typography.bodySmall)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "$${sale.total.formatMoney()}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                SyncStatusBadge(sale.syncStatus)
            }
        }
    }
}

@Composable
private fun SyncStatusBadge(status: SyncStatus) {
    val (label, color) = when (status) {
        SyncStatus.PENDING -> "Pendiente" to MaterialTheme.colorScheme.tertiary
        SyncStatus.SYNCING -> "Sincronizando" to MaterialTheme.colorScheme.primary
        SyncStatus.SYNCED -> "Sincronizada" to MaterialTheme.colorScheme.secondary
        SyncStatus.FAILED -> "Fallida" to MaterialTheme.colorScheme.error
    }
    Surface(color = color.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

private fun Double.formatMoney(): String {
    val cents = kotlin.math.round(this * 100).toLong()
    val sign = if (cents < 0) "-" else ""
    val abs = kotlin.math.abs(cents)
    return "$sign${abs / 100}.${(abs % 100).toString().padStart(2, '0')}"
}
