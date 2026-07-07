package com.easytecno0719.app.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.easytecno0719.app.domain.sync.SyncEngineState
import com.easytecno0719.app.presentation.theme.AppStatusColors
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DashboardScreen(
    onStartSale: () -> Unit,
    viewModel: DashboardViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Hola, ${state.currentUser?.usuario ?: ""} 👋", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Resumen del catálogo y ventas locales",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(onClick = onStartSale, shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Filled.PointOfSale, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Nueva venta")
            }
        }
        Spacer(Modifier.height(24.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatCard(
                icon = Icons.Filled.Inventory2,
                label = "Productos",
                value = state.productCount.toString(),
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                icon = Icons.Filled.People,
                label = "Clientes",
                value = state.clientCount.toString(),
                accent = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                icon = Icons.Filled.PendingActions,
                label = "Ventas pendientes",
                value = state.pendingSalesCount.toString(),
                accent = if (state.pendingSalesCount > 0) AppStatusColors.warning else AppStatusColors.success,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(24.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Sincronización con FileMaker", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(12.dp))

                SyncStateLine("Catálogo (productos/precios/series)", state.catalogSyncState)
                Spacer(Modifier.height(6.dp))
                SyncStateLine("Ventas pendientes", state.salesSyncState)

                state.lastMessage?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        it,
                        color = if (state.lastMessageIsError) MaterialTheme.colorScheme.error else AppStatusColors.success,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = viewModel::syncCatalog, enabled = !state.isSyncing) {
                        Text("Sincronizar catálogo")
                    }
                    OutlinedButton(onClick = viewModel::syncPendingSales, enabled = !state.isSyncing) {
                        Text("Subir ventas pendientes")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(icon: ImageVector, label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier
                    .size(36.dp)
                    .background(accent.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
            Spacer(Modifier.height(12.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SyncStateLine(label: String, state: SyncEngineState) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        when (state) {
            is SyncEngineState.Running -> {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("$label: ${state.stage}", style = MaterialTheme.typography.bodyMedium)
            }
            is SyncEngineState.Success -> {
                Dot(AppStatusColors.success)
                Spacer(Modifier.width(8.dp))
                Text(
                    "$label: ${state.summary.itemsProcessed} elemento(s) OK",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            is SyncEngineState.Failed -> {
                Dot(MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text("$label: ${state.reason}", style = MaterialTheme.typography.bodyMedium)
            }
            SyncEngineState.Idle -> {
                Dot(MaterialTheme.colorScheme.outline)
                Spacer(Modifier.width(8.dp))
                Text("$label: sin sincronizar todavía", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun Dot(color: Color) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.size(8.dp).background(color, CircleShape),
    )
}
