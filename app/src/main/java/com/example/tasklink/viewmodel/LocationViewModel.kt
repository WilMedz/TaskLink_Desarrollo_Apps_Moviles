package com.example.tasklink.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tasklink.data.location.LocationManager
import com.example.tasklink.data.location.LocationSource
import com.example.tasklink.data.repository.LocationConsentRepository
import com.example.tasklink.data.repository.LocationPrivacyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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

class LocationViewModel @JvmOverloads constructor(
    application: Application,
    private val privacyRepository: LocationConsentRepository =
        LocationPrivacyRepository(application),
    private val locationSource: LocationSource =
        LocationManager(application)
) : AndroidViewModel(application) {

    val privacyAccepted: StateFlow<Boolean> =
        privacyRepository.privacyAccepted

    private val _hasLocationPermission = MutableStateFlow(false)

    val hasLocationPermission: StateFlow<Boolean> =
        _hasLocationPermission.asStateFlow()

    private val _userLocation =
        MutableStateFlow<Pair<Double, Double>?>(null)

    val userLocation: StateFlow<Pair<Double, Double>?> =
        _userLocation.asStateFlow()

    private val _locationError = MutableStateFlow<String?>(null)

    val locationError: StateFlow<String?> =
        _locationError.asStateFlow()

    private var locationJob: Job? = null

    // Puntos de demostración, no ubicaciones verificadas del colegio.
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

    val academicMarkers: StateFlow<List<AcademicLocationMarker>> =
        _academicMarkers.asStateFlow()

    fun setPrivacyConsent(accepted: Boolean) {
        privacyRepository.setPrivacyConsent(accepted)

        if (!accepted) {
            stopLocationUpdates()
        }
    }

    fun updatePermissionState(granted: Boolean) {
        _hasLocationPermission.value = granted

        if (!granted) {
            stopLocationUpdates()
        }
    }

    fun startLocationUpdates() {
        if (
            !hasLocationPermission.value ||
            !privacyAccepted.value
        ) {
            stopLocationUpdates()
            return
        }

        if (locationJob?.isActive == true) return

        _locationError.value = null

        locationJob = viewModelScope.launch {
            try {
                locationSource.getLocationUpdates().collect { location ->
                    if (
                        hasLocationPermission.value &&
                        privacyAccepted.value
                    ) {
                        _userLocation.value = Pair(
                            location.latitude,
                            location.longitude
                        )
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: SecurityException) {
                _hasLocationPermission.value = false
                _userLocation.value = null
                _locationError.value =
                    "El permiso de ubicación ya no está disponible."
            } catch (_: Exception) {
                _userLocation.value = null
                _locationError.value =
                    "No se pudo obtener tu ubicación."
            }
        }
    }

    fun stopLocationUpdates() {
        locationJob?.cancel()
        locationJob = null
        _userLocation.value = null
    }
}