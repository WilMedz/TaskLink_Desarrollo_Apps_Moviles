@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.tasklink.viewmodel

import android.app.Application
import android.location.Location
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.core.app.ApplicationProvider
import com.example.tasklink.data.location.LocationSource
import com.example.tasklink.data.repository.LocationConsentRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeLocationConsentRepository :
    LocationConsentRepository {

    private val accepted = MutableStateFlow(false)

    override val privacyAccepted: StateFlow<Boolean> =
        accepted.asStateFlow()

    override fun setPrivacyConsent(accepted: Boolean) {
        this.accepted.value = accepted
    }
}

private class FakeLocationSource : LocationSource {

    val positions = MutableSharedFlow<Location>(
        extraBufferCapacity = 1
    )

    var starts = 0
    var stops = 0
    var failure: Exception? = null

    override fun getLocationUpdates(
        intervalMs: Long
    ): Flow<Location> = flow {
        starts++

        try {
            failure?.let { throw it }
            emitAll(positions)
        } finally {
            stops++
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(
    application = Application::class,
    sdk = [34]
)
class LocationViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var source: FakeLocationSource
    private lateinit var consent: FakeLocationConsentRepository
    private lateinit var owner: ViewModelStoreOwner
    private lateinit var viewModel: LocationViewModel

    @Before
    fun setUp() {
        source = FakeLocationSource()
        consent = FakeLocationConsentRepository()

        owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }

        val application =
            ApplicationProvider.getApplicationContext<Application>()

        val factory = viewModelFactory {
            initializer {
                LocationViewModel(
                    application = application,
                    privacyRepository = consent,
                    locationSource = source
                )
            }
        }

        viewModel = ViewModelProvider(
            owner,
            factory
        )[LocationViewModel::class.java]
    }

    @After
    fun tearDown() = runTest(mainDispatcherRule.dispatcher) {
        owner.viewModelStore.clear()
        runCurrent()
    }

    private fun authorize() {
        viewModel.setPrivacyConsent(true)
        viewModel.updatePermissionState(true)
    }

    private fun position() = Location("test").apply {
        latitude = -12.046374
        longitude = -77.042793
    }

    @Test
    fun withoutConsent_doesNotStartLocation() = runTest {
        viewModel.updatePermissionState(true)
        viewModel.startLocationUpdates()

        runCurrent()

        assertFalse(viewModel.privacyAccepted.value)
        assertEquals(0, source.starts)
        assertNull(viewModel.userLocation.value)
    }

    @Test
    fun withoutPermission_doesNotStartLocation() = runTest {
        viewModel.setPrivacyConsent(true)
        viewModel.startLocationUpdates()

        runCurrent()

        assertFalse(viewModel.hasLocationPermission.value)
        assertEquals(0, source.starts)
        assertNull(viewModel.userLocation.value)
    }

    @Test
    fun repeatedStart_doesNotDuplicateSubscription() = runTest {
        authorize()

        viewModel.startLocationUpdates()
        viewModel.startLocationUpdates()

        runCurrent()

        assertEquals(1, source.starts)
        assertEquals(0, source.stops)
    }

    @Test
    fun authorizedPosition_isPublished() = runTest {
        authorize()
        viewModel.startLocationUpdates()

        runCurrent()

        assertTrue(source.positions.tryEmit(position()))

        runCurrent()

        val coordinates = viewModel.userLocation.value

        assertNotNull(coordinates)
        assertEquals(
            -12.046374,
            coordinates!!.first,
            0.00001
        )
        assertEquals(
            -77.042793,
            coordinates.second,
            0.00001
        )
    }

    @Test
    fun revokingConsent_stopsAndClearsLocation() = runTest {
        authorize()
        viewModel.startLocationUpdates()

        runCurrent()

        assertTrue(source.positions.tryEmit(position()))
        runCurrent()

        assertNotNull(viewModel.userLocation.value)

        viewModel.setPrivacyConsent(false)
        runCurrent()

        assertFalse(viewModel.privacyAccepted.value)
        assertEquals(1, source.stops)
        assertNull(viewModel.userLocation.value)
    }

    @Test
    fun revokingPermission_stopsAndClearsLocation() = runTest {
        authorize()
        viewModel.startLocationUpdates()

        runCurrent()

        assertTrue(source.positions.tryEmit(position()))
        runCurrent()

        assertNotNull(viewModel.userLocation.value)

        viewModel.updatePermissionState(false)
        runCurrent()

        assertFalse(viewModel.hasLocationPermission.value)
        assertEquals(1, source.stops)
        assertNull(viewModel.userLocation.value)
    }

    @Test
    fun stoppedSubscription_canBeStartedAgain() = runTest {
        authorize()
        viewModel.startLocationUpdates()

        runCurrent()

        viewModel.stopLocationUpdates()
        runCurrent()

        assertEquals(1, source.starts)
        assertEquals(1, source.stops)
        assertNull(viewModel.userLocation.value)

        viewModel.startLocationUpdates()
        runCurrent()

        assertEquals(2, source.starts)
        assertEquals(1, source.stops)
    }

    @Test
    fun providerFailure_isReported() = runTest {
        source.failure = IOException(
            "Fallo del proveedor simulado"
        )

        authorize()
        viewModel.startLocationUpdates()

        runCurrent()

        assertEquals(1, source.starts)
        assertEquals(1, source.stops)
        assertNull(viewModel.userLocation.value)
        assertEquals(
            "No se pudo obtener tu ubicación.",
            viewModel.locationError.value
        )
    }
}