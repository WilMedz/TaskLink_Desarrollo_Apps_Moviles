package com.example.tasklink.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.data.repository.PreferencesRepository
import com.example.tasklink.viewmodel.ProfileViewModel
import com.example.tasklink.ui.components.PageHeader
@Composable
fun ProfileScreen() {
    val applicationContext = LocalContext.current.applicationContext

    val repository = remember(applicationContext) {
        PreferencesRepository(applicationContext)
    }

    val factory = remember(repository) {
        ProfileViewModel.factory(repository)
    }

    val profileViewModel: ProfileViewModel = viewModel(
        factory = factory
    )

    val state by profileViewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(
            title = "Preferencias",
            subtitle = "Administra las opciones de tu cuenta."
        )

        Text(
            text = "Notificaciones",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = "Esta opción guarda tu preferencia. " +
                    "El envío de notificaciones todavía no está implementado."
        )

        if (state.isLoading) {
            CircularProgressIndicator()
        }

        Switch(
            checked = state.notificationsEnabled,
            onCheckedChange = profileViewModel::setNotificationsEnabled,
            enabled = !state.isLoading && !state.isSaving,
            modifier = Modifier.semantics {
                contentDescription = "Preferencia de notificaciones"
            }
        )

        if (state.isSaving) {
            Text("Guardando...")
        }

        state.message?.let { message ->
            Text(message)
        }
    }
}