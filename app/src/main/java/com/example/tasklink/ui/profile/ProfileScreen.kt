package com.example.tasklink.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.data.repository.PreferencesRepository
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.viewmodel.ProfileViewModel
import com.example.tasklink.TaskLinkApp
import com.example.tasklink.data.remote.RetrofitClient
import com.example.tasklink.data.repository.BackendProfileAccountRepository
import com.example.tasklink.data.repository.ProfileAccountApi
import com.example.tasklink.util.AppRole

@Composable
fun ProfileScreen(
    onLogout: () -> Unit
) {
    val applicationContext = LocalContext.current.applicationContext

    val repository = remember(applicationContext) {
        PreferencesRepository(applicationContext)
    }

    val storage = TaskLinkApp.get().storage()

    val accountRepository = remember(storage) {
        val api = RetrofitClient.build(storage)
            .create(ProfileAccountApi::class.java)

        BackendProfileAccountRepository(
            api = api,
            storage = storage
        )
    }

    val factory = remember(repository, accountRepository) {
        ProfileViewModel.factory(
            repository = repository,
            accountRepository = accountRepository
        )
    }

    val profileViewModel: ProfileViewModel = viewModel(
        factory = factory
    )

    val state by profileViewModel.uiState.collectAsStateWithLifecycle()
    val enabled = !state.isLoading && !state.isSaving

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = 20.dp,
                vertical = 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        PageHeader(
            title = "Mi perfil",
            subtitle = "Personaliza tu experiencia en TaskLink."
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Una experiencia a tu medida",
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = "Revisa tus preferencias y decide " +
                            "cómo utilizar la aplicación.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        ProfileSection {
            Text(
                text = "Mi cuenta",
                style = MaterialTheme.typography.titleLarge
            )

            if (state.isAccountLoading) {
                CircularProgressIndicator()

                Text(
                    text = "Consultando información...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            state.account?.let { account ->
                Text(
                    text = "Correo electrónico",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = account.email,
                    style = MaterialTheme.typography.bodyLarge
                )

                Text(
                    text = "Rol",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = when (account.role) {
                        AppRole.ADMIN -> "Administrador"
                        AppRole.DOCENTE -> "Docente"
                        AppRole.ESTUDIANTE -> "Estudiante"
                        AppRole.TUTOR -> "Apoderado"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Correo verificado",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (account.roleChanged) {
                    Text(
                        text = "Tu rol ha cambiado. Cierra sesión y " +
                                "vuelve a ingresar para actualizar tus accesos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            state.accountMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            OutlinedButton(
                onClick = profileViewModel::refreshAccount,
                enabled = !state.isAccountLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Actualizar cuenta")
            }
        }

        ProfileSection {
            Text(
                text = "Preferencias",
                style = MaterialTheme.typography.titleLarge
            )

            if (state.isLoading) {
                CircularProgressIndicator()
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .toggleable(
                        value = state.notificationsEnabled,
                        enabled = enabled,
                        role = Role.Switch,
                        onValueChange =
                            profileViewModel::setNotificationsEnabled
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Notificaciones",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = when {
                            state.isLoading -> "Cargando preferencia..."
                            state.isSaving -> "Guardando..."
                            state.notificationsEnabled ->
                                "Preferencia activada"
                            else -> "Preferencia desactivada"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = state.notificationsEnabled,
                    onCheckedChange = null,
                    enabled = enabled
                )
            }

            Text(
                text = "Esta opción guarda tu preferencia. " +
                        "El envío de notificaciones todavía " +
                        "no está implementado.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            state.message?.let { message ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor =
                        MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        ProfileSection {
            Text(
                text = "Tu privacidad",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = "Compartir tu ubicación es opcional.",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "Puedes consultar el mapa sin compartir " +
                        "tu posición. Desde Mapa puedes autorizar " +
                        "su uso o dejar de compartirla.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ProfileSection {
            Text(
                text = "Sesión",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = "Cierra tu sesión cuando termines de " +
                        "utilizar la aplicación en este dispositivo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.error
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Cerrar sesión")
            }
        }
    }
}

@Composable
private fun ProfileSection(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}