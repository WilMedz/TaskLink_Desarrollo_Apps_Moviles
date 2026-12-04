package com.example.tasklink.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.TaskLinkApp
import com.example.tasklink.data.remote.RetrofitClient
import com.example.tasklink.data.repository.AdminAccountsApi
import com.example.tasklink.data.repository.RetrofitAdminAccountsRepository
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.util.AppRole
import com.example.tasklink.viewmodel.AdminAccountsViewModel

@Composable
fun AdminAccountsScreen(
    onBack: () -> Unit,
    onOpenAssignments: () -> Unit
) {
    val storage = TaskLinkApp.get().storage()

    val repository = remember(storage) {
        val api = RetrofitClient.build(storage)
            .create(AdminAccountsApi::class.java)

        RetrofitAdminAccountsRepository(api)
    }

    val factory = remember(repository) {
        AdminAccountsViewModel.factory(repository)
    }

    val accountsViewModel: AdminAccountsViewModel = viewModel(
        factory = factory
    )

    val state by accountsViewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(state.page) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 16.dp,
            end = 20.dp,
            bottom = 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TextButton(onClick = onBack) {
                Text("Volver al inicio")
            }
        }

        item {
            PageHeader(
                title = "Usuarios",
                subtitle = "Comprueba que docentes y estudiantes tengan el rol correcto y estén activos."
            )
        }

        item {
            OutlinedButton(
                onClick = accountsViewModel::refresh,
                enabled = !state.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Actualizar lista")
            }
        }

        if (state.isLoading) {
            item {
                CircularProgressIndicator()
            }
        } else if (state.error != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ) {
                    Text(
                        text = state.error.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            item {
                Text(
                    text = "Cuentas registradas: ${state.totalElements}",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (state.accounts.isEmpty()) {
                item {
                    Text(
                        text = "No hay cuentas en esta página.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(
            items = state.accounts,
            key = { it.uid }
        ) { account ->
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (account.active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        contentColor = if (account.active) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        }
                    ) {
                        Text(
                            text = if (account.active) {
                                "Activa"
                            } else {
                                "Desactivada"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 6.dp
                            )
                        )
                    }

                    Text(
                        text = when (account.role) {
                            AppRole.ADMIN -> "Administrador"
                            AppRole.DOCENTE -> "Docente"
                            AppRole.ESTUDIANTE -> "Estudiante"
                            AppRole.TUTOR -> "Apoderado"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )

                    account.displayName?.takeIf { it.isNotBlank() }?.let { name ->
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Text(
                        text = "UID de Firebase",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    SelectionContainer {
                        Text(
                            text = account.uid,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        if (
            !state.isLoading &&
            state.error == null &&
            state.totalPages > 0
        ) {
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Página ${state.page + 1} " +
                                "de ${state.totalPages}",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = accountsViewModel::previousPage,
                            enabled = state.page > 0,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Anterior")
                        }

                        OutlinedButton(
                            onClick = accountsViewModel::nextPage,
                            enabled = state.page + 1 < state.totalPages,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Siguiente")
                        }
                    }
                }
            }
        }

        if (!state.isLoading && state.error == null && state.accounts.isNotEmpty()) {
            item {
                OutlinedButton(onClick = onOpenAssignments) {
                    Text("Continuar a asignaciones")
                }
            }
        }
    }
}
