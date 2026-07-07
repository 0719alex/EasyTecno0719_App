package com.easytecno0719.app.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.ui.graphics.vector.ImageVector

/** Destinos del menú principal, mostrados en la `NavigationBar` inferior (igual en Desktop y Android). */
enum class AppDestination(val label: String, val icon: ImageVector) {
    DASHBOARD("Inicio", Icons.Filled.Dashboard),
    VENTAS("Nueva venta", Icons.Filled.PointOfSale),
    PRODUCTOS("Productos", Icons.Filled.Inventory2),
    CLIENTES("Clientes", Icons.Filled.People),
    FACTURAS("Facturas", Icons.Filled.ReceiptLong),
}
