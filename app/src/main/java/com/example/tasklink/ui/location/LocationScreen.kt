package com.example.tasklink.ui.location

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
    val privacyAccepted by locationViewModel.privacyAccepted.collectAsState()
    val hasPermission by locationViewModel.hasLocationPermission.collectAsState()
    val userLocation by locationViewModel.userLocation.collectAsState()
    val academicMarkers by locationViewModel.academicMarkers.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        locationViewModel.updatePermissionState(granted)

        if (granted && locationViewModel.privacyAccepted.value) {
            locationViewModel.startLocationUpdates()
        }
    }

    LaunchedEffect(privacyAccepted) {
        if (privacyAccepted) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            locationViewModel.updatePermissionState(granted)
            if (granted) {
                locationViewModel.startLocationUpdates()
            }
            if (!granted) {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(-12.046374, -77.042793), 15f)
    }

    LaunchedEffect(userLocation) {
        userLocation?.let { (lat, lng) ->
            cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(lat, lng), 16f)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!privacyAccepted) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text("Privacidad de Ubicación", fontWeight = FontWeight.Bold) },
                text = { Text("TaskLink usará tu ubicación solo para mostrar aulas y entregas de tareas en el mapa.") },
                confirmButton = {
                    Button(onClick = { locationViewModel.setPrivacyConsent(true) }) {
                        Text("Aceptar")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { locationViewModel.setPrivacyConsent(false) }) {
                        Text("Cancelar")
                    }
                }
            )
        } else {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = hasPermission)
            ) {
                academicMarkers.forEach { marker ->
                    val state = remember(marker.id) {
                        MarkerState(position = LatLng(marker.latitude, marker.longitude))
                    }
                    Marker(state = state, title = marker.title, snippet = marker.snippet)
                }
            }

            if (!hasPermission) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .align(Alignment.TopCenter)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Permiso de GPS requerido", style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }) {
                            Text("Activar")
                        }
                    }
                }
            }
        }
    }
}
