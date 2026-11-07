package com.example.tasklink.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class LocationManager(context: Context) : LocationSource {
    private val applicationContext = context.applicationContext

    private val fusedLocationClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(
            applicationContext
        )
    }

    private fun hasPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineGranted || coarseGranted
    }

    @SuppressLint("MissingPermission")
    override fun getLocationUpdates(
        intervalMs: Long
    ): Flow<Location> = callbackFlow {
        require(intervalMs >= 1_000L) {
            "El intervalo de ubicación es demasiado corto."
        }

        if (!hasPermission()) {
            close(
                SecurityException(
                    "No hay permiso de ubicación."
                )
            )
            return@callbackFlow
        }

        val closed = AtomicBoolean(false)

        val request = LocationRequest.Builder(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            intervalMs
        )
            .setMinUpdateIntervalMillis(intervalMs / 2)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                if (!closed.get()) {
                    result.lastLocation?.let {
                        trySend(it)
                    }
                }
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(
                request,
                callback,
                Looper.getMainLooper()
            )
                .addOnFailureListener { exception ->
                    close(exception)
                }
                .addOnSuccessListener {
                    // Cubre  cancelación  durante el registro.
                    if (closed.get()) {
                        fusedLocationClient.removeLocationUpdates(callback)
                    }
                }
        } catch (exception: SecurityException) {
            close(exception)
        }

        awaitClose {
            closed.set(true)
            fusedLocationClient.removeLocationUpdates(callback)
        }
    }

    @SuppressLint("MissingPermission")
    fun getLastLocation(
        onSuccess: (Location?) -> Unit
    ) {
        if (!hasPermission()) {
            onSuccess(null)
            return
        }

        try {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    onSuccess(location)
                }
                .addOnFailureListener {
                    onSuccess(null)
                }
        } catch (_: SecurityException) {
            onSuccess(null)
        }
    }
}