package com.example.tasklink.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tasklink.ui.navigation.TaskLinkNavigation
import com.example.tasklink.ui.theme.TaskLinkTheme
import com.example.tasklink.util.AppRole

class UiPreviewActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            TaskLinkTheme {
                UiPreviewScreen()
            }
        }
    }
}

@Composable
private fun UiPreviewScreen() {
    var selectedRole by remember {
        mutableStateOf<AppRole?>(null)
    }

    val role = selectedRole

    if (role == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Prueba de interfaz",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Selecciona un rol de ejemplo. " +
                        "Esta vista no inicia sesión ni concede acceso al backend.",
                style = MaterialTheme.typography.bodyMedium
            )

            AppRole.entries.forEach { previewRole ->
                Button(
                    onClick = {
                        selectedRole = previewRole
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(roleLabel(previewRole))
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    )
                ) {
                    Text(
                        text = "Vista de prueba · ${roleLabel(role)}",
                        style = MaterialTheme.typography.labelLarge
                    )

                    TextButton(
                        onClick = {
                            selectedRole = null
                        }
                    ) {
                        Text("Cambiar rol de prueba")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                key(role) {
                    TaskLinkNavigation(
                        role = role,
                        onLogout = {
                            selectedRole = null
                        }
                    )
                }
            }
        }
    }
}

private fun roleLabel(role: AppRole): String {
    return when (role) {
        AppRole.ADMIN -> "Administrador"
        AppRole.DOCENTE -> "Docente"
        AppRole.ESTUDIANTE -> "Estudiante"
        AppRole.TUTOR -> "Apoderado"
    }
}