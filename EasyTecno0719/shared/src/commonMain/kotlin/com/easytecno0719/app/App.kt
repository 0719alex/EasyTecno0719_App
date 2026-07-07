package com.easytecno0719.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.easytecno0719.app.core.time.currentTimeMillis
import com.easytecno0719.app.domain.repository.AuthRepository
import com.easytecno0719.app.domain.usecase.LogoutUseCase
import com.easytecno0719.app.presentation.clients.ClientsScreen
import com.easytecno0719.app.presentation.dashboard.DashboardScreen
import com.easytecno0719.app.presentation.invoices.InvoicesScreen
import com.easytecno0719.app.presentation.license.LicenseScreen
import com.easytecno0719.app.presentation.login.LoginScreen
import com.easytecno0719.app.presentation.navigation.AppDestination
import com.easytecno0719.app.presentation.navigation.BackHandler
import com.easytecno0719.app.presentation.navigation.MainScaffold
import com.easytecno0719.app.presentation.navigation.rememberExitAppAction
import com.easytecno0719.app.presentation.products.ProductDetailScreen
import com.easytecno0719.app.presentation.products.ProductsScreen
import com.easytecno0719.app.presentation.sales.SaleScreen
import com.easytecno0719.app.presentation.theme.EasyTecnoTheme
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private sealed class AppRoute {
    data object License : AppRoute()
    data object Login : AppRoute()
    data object Main : AppRoute()
}

/** Pantallas de pantalla completa que se apilan sobre el shell principal (sin barra de navegación). */
private sealed class OverlayRoute {
    data object Sale : OverlayRoute()
    data class ProductDetail(val ccProducto: String) : OverlayRoute()
}

/** Ventana de tiempo para el patrón "doble tap para salir" al presionar atrás. */
private const val EXIT_CONFIRMATION_WINDOW_MS = 2000L

@Composable
@Preview
fun App() {
    EasyTecnoTheme {
        var route by remember { mutableStateOf<AppRoute>(AppRoute.License) }
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val exitApp = rememberExitAppAction()
        var lastBackPressAt by remember { mutableStateOf(0L) }

        // Handler "de respaldo": solo actúa cuando ninguna pantalla interna (p. ej. MainApp)
        // consumió el evento de retroceso antes. Implementa doble-tap-para-salir.
        BackHandler(enabled = true) {
            val now = currentTimeMillis()
            if (now - lastBackPressAt < EXIT_CONFIRMATION_WINDOW_MS) {
                exitApp()
            } else {
                lastBackPressAt = now
                scope.launch { snackbarHostState.showSnackbar("Presiona de nuevo para salir") }
            }
        }

        // Fondo garantizado para TODA la app: sin esto, cualquier pantalla que no use
        // `Scaffold` (License, Login, ProductDetail) queda transparente y se ve negra.
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            when (route) {
                is AppRoute.License -> LicenseScreen(onLicensed = { route = AppRoute.Login })
                is AppRoute.Login -> LoginScreen(onLoggedIn = { route = AppRoute.Main })
                is AppRoute.Main -> MainApp(onLoggedOut = { route = AppRoute.Login })
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars),
            )
        }
    }
}

@Composable
private fun MainApp(onLoggedOut: () -> Unit) {
    val authRepository = koinInject<AuthRepository>()
    val logoutUseCase = koinInject<LogoutUseCase>()
    val currentUser by authRepository.currentUser.collectAsState()
    val scope = rememberCoroutineScope()

    var destination by remember { mutableStateOf(AppDestination.DASHBOARD) }
    var overlay by remember { mutableStateOf<OverlayRoute?>(null) }

    // "Atrás" dentro de la app: primero cierra cualquier pantalla de pantalla completa
    // (Venta / Detalle de producto); si no hay ninguna abierta, vuelve a la pestaña de
    // Inicio. Solo cuando ya no queda nada de esto por deshacer, el evento "cae" al
    // handler de doble-tap-para-salir definido en App().
    BackHandler(enabled = overlay != null || destination != AppDestination.DASHBOARD) {
        when {
            overlay != null -> overlay = null
            destination != AppDestination.DASHBOARD -> destination = AppDestination.DASHBOARD
        }
    }

    val currentOverlay = overlay
    if (currentOverlay != null) {
        when (currentOverlay) {
            is OverlayRoute.Sale -> SaleScreen(onBack = { overlay = null })
            is OverlayRoute.ProductDetail -> ProductDetailScreen(
                ccProducto = currentOverlay.ccProducto,
                onBack = { overlay = null },
            )
        }
        return
    }

    MainScaffold(
        currentDestination = destination,
        onDestinationSelected = { selected ->
            if (selected == AppDestination.VENTAS) {
                overlay = OverlayRoute.Sale
            } else {
                destination = selected
            }
        },
        usuario = currentUser?.usuario ?: "",
        onLogout = {
            scope.launch {
                logoutUseCase()
                destination = AppDestination.DASHBOARD
                onLoggedOut()
            }
        },
    ) { current ->
        when (current) {
            AppDestination.DASHBOARD -> DashboardScreen(onStartSale = { overlay = OverlayRoute.Sale })
            AppDestination.VENTAS -> Unit // se maneja como overlay de pantalla completa
            AppDestination.PRODUCTOS -> ProductsScreen(
                onProductClick = { product -> overlay = OverlayRoute.ProductDetail(product.ccProducto) },
            )
            AppDestination.CLIENTES -> ClientsScreen()
            AppDestination.FACTURAS -> InvoicesScreen()
        }
    }
}
