package com.example.tasklink.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.data.repository.FirebaseEmailAuthRepository
import com.example.tasklink.viewmodel.FirebaseAuthViewModel
import com.example.tasklink.ui.components.PageHeader
@Composable
fun FirebaseAuthScreen() {
    val repository = remember {
        FirebaseEmailAuthRepository()
    }

    val factory = remember(repository) {
        FirebaseAuthViewModel.factory(repository)
    }

    val authViewModel: FirebaseAuthViewModel = viewModel(
        factory = factory
    )

    val state by authViewModel.uiState.collectAsStateWithLifecycle()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(
            title = "Acceso a tu cuenta",
            subtitle = "Identificación mediante Firebase Authentication."
        )

        Text(
            "Esta prueba verifica tu cuenta. No concede acceso administrativo ni inicia la sesión del backend."
        )

        val account = state.account

        if (account == null) {
            Text(
                "El correo y la contraseña se envían a Firebase para autenticarte. La aplicación no guarda tu contraseña."
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Correo electrónico") },
                enabled = !state.isBusy,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Contraseña") },
                enabled = !state.isBusy,
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                enabled = !state.isBusy,
                onClick = {
                    authViewModel.signIn(email, password)
                    password = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Iniciar sesión")
            }
        } else {
            Text(
                text = "Cuenta: ${account.email ?: "Sin correo disponible"}"
            )

            Text(
                text = if (account.emailVerified) {
                    "Correo verificado"
                } else {
                    "Correo pendiente de verificación"
                }
            )

            if (!account.emailVerified) {
                Button(
                    onClick = authViewModel::sendVerificationEmail,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Enviar correo de verificación")
                }
            }

            OutlinedButton(
                onClick = authViewModel::refreshAccount,
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Actualizar estado de la cuenta")
            }

            OutlinedButton(
                onClick = {
                    password = ""
                    authViewModel.signOut()
                },
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cerrar sesión de Firebase")
            }
        }

        if (state.isBusy) {
            CircularProgressIndicator()
        }

        state.message?.let {
            Text(it)
        }
    }
}