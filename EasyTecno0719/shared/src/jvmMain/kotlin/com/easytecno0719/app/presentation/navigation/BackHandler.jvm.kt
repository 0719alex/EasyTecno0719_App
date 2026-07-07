package com.easytecno0719.app.presentation.navigation

import androidx.compose.runtime.Composable

/** Desktop no tiene botón físico de retroceso: no hay nada que interceptar. */
@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
    // no-op
}

/** En Desktop, "salir" lo maneja la ventana misma (onCloseRequest); no aplica aquí. */
@Composable
actual fun rememberExitAppAction(): () -> Unit = {}
