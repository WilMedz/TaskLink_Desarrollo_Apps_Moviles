package com.example.tasklink.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.data.repository.BackendIdentityApi
import com.example.tasklink.data.repository.BackendIdentityRepository
import com.example.tasklink.data.repository.FirebaseSdkTokenProvider
import com.example.tasklink.viewmodel.BackendIdentityViewModel
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import androidx.compose.material3.Surface
import com.example.tasklink.ui.theme.TaskLinkTheme
class BackendIdentityTestActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            TaskLinkTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BackendIdentityTestScreen()
                }
            }
        }
    }
}

@Composable
private fun BackendIdentityTestScreen() {
    val repository = remember {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        val api = Retrofit.Builder()
            .baseUrl("http://localhost:8080/api/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BackendIdentityApi::class.java)

        BackendIdentityRepository(
            api = api,
            tokenProvider = FirebaseSdkTokenProvider()
        )
    }

    val factory = remember(repository) {
        BackendIdentityViewModel.factory(repository)
    }

    val identityViewModel: BackendIdentityViewModel = viewModel(
        factory = factory
    )

    val state by identityViewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Prueba Firebase y backend",
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            "Primero inicia sesión en la entrada Prueba Firebase. " +
                    "Después vuelve aquí."
        )

        Text(
            "Esta prueba requiere el backend ejecutándose " +
                    "y la conexión USB configurada."
        )

        Button(
            onClick = identityViewModel::verifyIdentity,
            enabled = !state.isLoading
        ) {
            Text("Comprobar identidad en el backend")
        }

        if (state.isLoading) {
            CircularProgressIndicator()
        }

        state.message?.let {
            Text(it)
        }

        state.identity?.let { identity ->
            Text("Identidad coincidente confirmada.")

            Text(
                if (identity.emailVerified) {
                    "Correo verificado"
                } else {
                    "Correo pendiente de verificación"
                }
            )
        }
    }
}