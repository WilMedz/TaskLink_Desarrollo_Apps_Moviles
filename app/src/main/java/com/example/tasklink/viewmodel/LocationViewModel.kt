package com.example.tasklink.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tasklink.data.location.LocationManager
import com.example.tasklink.data.repository.LocationPrivacyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AcademicLocationMarker(
    val id: String,
    val title: String,
    val snippet: String,
    val latitude: Double,
    val longitude: Double
)

class LocationViewModel(application: Application) : AndroidViewModel(application) {

    private val privacyRepository = LocationPrivacyRepository(application)
    private val locationManager = LocationManager(application)

    val privacyAccepted: StateFlow<Boolean> = privacyRepository.privacyAccepted

    private val _hasLocationPermission = MutableStateFlow(false)
    val hasLocationPermission: StateFlow<Boolean> = _hasLocationPermission.asStateFlow()

    private val _userLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val userLocation: StateFlow<Pair<Double, Double>?> = _userLocation.asStateFlow()

    private val _academicMarkers = MutableStateFlow(
        listOf(
            AcademicLocationMarker(
                id = "1",
                title = "Aula 301 - Entrega Tarea Algoritmos",
                snippet = "Sede Central - Campus Universitario",
                latitude = -12.046374,
                longitude = -77.042793
            ),
            AcademicLocationMarker(
                id = "2",
                title = "Laboratorio de Sistemas",
                snippet = "Pabellón B - Segundo Piso",
                latitude = -12.047500,
                longitude = -77.043500
            ),
            AcademicLocationMarker(
                id = "3",
                title = "Biblioteca Central",
                snippet = "Zona de Estudio y Asesoría",
                latitude = -12.045200,
                longitude = -77.041800
            )
        )
    )
    val academicMarkers: StateFlow<List<AcademicLocationMarker>> = _academicMarkers.asStateFlow()

    fun setPrivacyConsent(accepted: Boolean) {
        privacyRepository.setPrivacyConsent(accepted)
    }

    fun updatePermissionState(granted: Boolean) {
        _hasLocationPermission.value = granted
        if (granted && privacyAccepted.value) {
            startLocationUpdates()
        }
    }

    fun startLocationUpdates() {
        if (!hasLocationPermission.value || !privacyAccepted.value) return
        
        viewModelScope.launch {
            locationManager.getLocationUpdates().collect { location ->
                _userLocation.value = Pair(location.latitude, location.longitude)
            }
        }
    }

    fun updateUserLocation(lat: Double, lng: Double) {
        _userLocation.value = Pair(lat, lng)
    }
}
