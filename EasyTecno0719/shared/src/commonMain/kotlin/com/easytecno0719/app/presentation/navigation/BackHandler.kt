package com.easytecno0719.app.presentation.navigation

import androidx.compose.runtime.Composable

/**
 * Intercepta el botón físico/gesto de retroceso. En Android delega al `BackHandler` de
 * `androidx.activity.compose`; en Desktop no existe un botón de retroceso físico, así
 * que la implementación es un no-op.
 */
@Composable
expect fun BackHandler(enabled: Boolean = true, onBack: () -> Unit)

/** Devuelve una acción para cerrar la aplicación (usada tras el "doble tap para salir"). */
@Composable
expect fun rememberExitAppAction(): () -> Unit
