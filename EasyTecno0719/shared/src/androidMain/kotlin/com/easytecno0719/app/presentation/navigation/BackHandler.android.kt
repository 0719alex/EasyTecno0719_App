package com.easytecno0719.app.presentation.navigation

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
    androidx.activity.compose.BackHandler(enabled = enabled, onBack = onBack)
}

@Composable
actual fun rememberExitAppAction(): () -> Unit {
    val activity = LocalContext.current as? Activity
    return { activity?.finish() }
}
