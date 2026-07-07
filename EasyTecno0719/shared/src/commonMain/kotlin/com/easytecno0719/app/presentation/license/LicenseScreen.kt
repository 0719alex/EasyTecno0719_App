package com.easytecno0719.app.presentation.license

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.easytecno0719.app.presentation.components.legibleTextFieldColors
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LicenseScreen(
    onLicensed: () -> Unit,
    viewModel: LicenseViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    // La licencia solo se pide una vez: si ya estaba validada, se salta esta pantalla.
    LaunchedEffect(state.checkingExistingLicense, state.alreadyValidated) {
        if (!state.checkingExistingLicense && state.alreadyValidated) onLicensed()
    }

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (state.checkingExistingLicense) {
            CircularProgressIndicator()
            return@Column
        }

        Text("Activación de licencia", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "Ingresa el serial entregado para habilitar esta aplicación en este equipo. Solo se solicitará una vez.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = state.serialInput,
            onValueChange = viewModel::onSerialChanged,
            label = { Text("Serial de licencia") },
            singleLine = true,
            colors = legibleTextFieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )

        state.errorMessage?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { viewModel.activate(onSuccess = onLicensed) },
            enabled = !state.isValidating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.isValidating) "Validando..." else "Activar")
        }
    }
}
