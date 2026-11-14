package com.example.tasklink.ui.location

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.ui.components.PageHeader
import com.example.tasklink.viewmodel.LocationViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun LocationScreen(
    locationViewModel: LocationViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val privacyAccepted by locationViewModel.privacyAccepted
        .collectAsStateWithLifecycle()

    val hasPermission by locationViewModel.hasLocationPermission
        .collectAsStateWithLifecycle()

    val userLocation by locationViewModel.userLocation
        .collectAsStateWithLifecycle()

    val academicMarkers by locationViewModel.academicMarkers
        .collectAsStateWithLifecycle()

    val locationError by locationViewModel.locationError
        .collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        locationViewModel.updatePermissionState(granted)

        val screenIsActive = lifecycleOwner.lifecycle.currentState
            .isAtLeast(Lifecycle.State.RESUMED)

        if (
            granted &&
            locationViewModel.privacyAccepted.value &&
            screenIsActive
        ) {
            locationViewModel.startLocationUpdates()
        } else {
            locationViewModel.stopLocationUpdates()
        }
    }

    DisposableEffect(
        lifecycleOwner,
        locationViewModel,
        privacyAccepted,
        context
    ) {
        fun refreshLocationAccess() {
            val granted = hasLocationPermission(context)

            locationViewModel.updatePermissionState(granted)

            val screenIsActive = lifecycleOwner.lifecycle.currentState
                .isAtLeast(Lifecycle.State.RESUMED)

            if (privacyAccepted && granted && screenIsActive) {
                locationViewModel.startLocationUpdates()
            } else {
                locationViewModel.stopLocationUpdates()
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    refreshLocationAccess()
                }

                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    locationViewModel.stopLocationUpdates()
                }

                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        refreshLocationAccess()

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            locationViewModel.stopLocationUpdates()
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(-12.046374, -77.042793),
            15f
        )
    }

    val showMyLocation =
        privacyAccepted &&
                hasPermission &&
                hasLocationPermission(context)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 24.dp,
            end = 20.dp,
            bottom = 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            PageHeader(
                title = "Mapa",
                subtitle = "Explora las ubicaciones disponibles."
            )
        }

        item {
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
                GoogleMap(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(24.dp)),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(
                        isMyLocationEnabled = showMyLocation
                    ),
                    uiSettings = MapUiSettings(
                        myLocationButtonEnabled = false
                    )
                ) {
                    academicMarkers.forEach { marker ->
                        val markerState = remember(
                            marker.id,
                            marker.latitude,
                            marker.longitude
                        ) {
                            MarkerState(
                                position = LatLng(
                                    marker.latitude,
                                    marker.longitude
                                )
                            )
                        }

                        Marker(
                            state = markerState,
                            title = marker.title,
                            snippet = marker.snippet
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Puntos de demostración",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Los marcadores todavía no representan " +
                                "ubicaciones verificadas del colegio.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Tu ubicación",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = "Puedes consultar el mapa sin " +
                                "compartir tu posición.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!privacyAccepted) {
                        Text(
                            text = "Si lo autorizas, mostraremos tu posición " +
                                    "mientras esta pantalla esté activa.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                locationViewModel.setPrivacyConsent(true)

                                if (!hasLocationPermission(context)) {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Usar mi ubicación")
                        }
                    } else {
                        if (!hasPermission) {
                            Text(
                                text = "Falta el permiso de ubicación. " +
                                        "Puedes continuar utilizando el mapa.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Solicitar permiso")
                            }

                            TextButton(
                                onClick = {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse(
                                            "package:${context.packageName}"
                                        )
                                    )

                                    context.startActivity(intent)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Abrir ajustes de la aplicación")
                            }
                        }

                        if (
                            hasPermission &&
                            userLocation == null &&
                            locationError == null
                        ) {
                            Text(
                                text = "Esperando ubicación. Comprueba que " +
                                        "la ubicación del dispositivo esté activada.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (showMyLocation) {
                            userLocation?.let { coordinates ->
                                Button(
                                    onClick = {
                                        cameraPositionState.position =
                                            CameraPosition.fromLatLngZoom(
                                                LatLng(
                                                    coordinates.first,
                                                    coordinates.second
                                                ),
                                                16f
                                            )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Centrar en mi ubicación")
                                }
                            }
                        }

                        locationError?.let { message ->
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                locationViewModel.setPrivacyConsent(false)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Dejar de usar mi ubicación")
                        }
                    }
                }
            }
        }
    }
}

private fun hasLocationPermission(context: Context): Boolean {
    val fineGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    val coarseGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    return fineGranted || coarseGranted
}