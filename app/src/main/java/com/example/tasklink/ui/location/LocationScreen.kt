package com.example.tasklink.ui.location

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tasklink.viewmodel.LocationViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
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

            if (
                privacyAccepted &&
                granted &&
                lifecycleOwner.lifecycle.currentState
                    .isAtLeast(Lifecycle.State.RESUMED)
            ) {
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

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                isMyLocationEnabled = showMyLocation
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

        Card(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Puntos de demostración. " +
                        "Aún no representan ubicaciones verificadas del colegio.",
                modifier = Modifier.padding(12.dp)
            )
        }

        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Puedes consultar el mapa sin compartir tu ubicación."
                )

                if (!privacyAccepted) {
                    Text(
                        "Si lo autorizas, mostraremos tu posición " +
                                "mientras esta pantalla esté activa."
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
                        }
                    ) {
                        Text("Usar mi ubicación")
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            locationViewModel.setPrivacyConsent(false)
                        }
                    ) {
                        Text("Dejar de usar mi ubicación")
                    }

                    if (!hasPermission) {
                        Text(
                            "No se ha concedido el permiso. " +
                                    "Puedes continuar usando el mapa."
                        )

                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        ) {
                            Text("Solicitar permiso")
                        }

                        TextButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            }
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
                            "Esperando ubicación. Comprueba que la ubicación " +
                                    "del dispositivo esté activada."
                        )
                    }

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
                            }
                        ) {
                            Text("Centrar en mi ubicación")
                        }
                    }

                    locationError?.let {
                        Text(it)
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