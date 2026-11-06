@file:OptIn(ExperimentalCoroutinesApi::class)

package com.example.tasklink.viewmodel

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import android.app.Application
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class LocationMainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class LocationViewModelTest {

    @get:Rule
    val mainDispatcherRule = LocationMainDispatcherRule()

    @Test
    fun `initial state has academic markers loaded`() = runTest {
        val viewModel = LocationViewModel(ApplicationProvider.getApplicationContext())
        val markers = viewModel.academicMarkers.value

        assertNotNull(markers)
        assertTrue(markers.isNotEmpty())
        assertEquals(3, markers.size)
        assertEquals("Aula 301 - Entrega Tarea Algoritmos", markers[0].title)
    }

    @Test
    fun `privacy consent update modifies state`() = runTest {
        val viewModel = LocationViewModel(ApplicationProvider.getApplicationContext())
        
        viewModel.setPrivacyConsent(true)
        assertTrue(viewModel.privacyAccepted.value)

        viewModel.setPrivacyConsent(false)
        assertFalse(viewModel.privacyAccepted.value)
    }

    @Test
    fun `permission state update modifies hasLocationPermission`() = runTest {
        val viewModel = LocationViewModel(ApplicationProvider.getApplicationContext())

        viewModel.updatePermissionState(true)
        assertTrue(viewModel.hasLocationPermission.value)

        viewModel.updatePermissionState(false)
        assertFalse(viewModel.hasLocationPermission.value)
    }

    @Test
    fun `updateUserLocation sets user location coordinates`() = runTest {
        val viewModel = LocationViewModel(ApplicationProvider.getApplicationContext())

        viewModel.updateUserLocation(-12.046374, -77.042793)
        val location = viewModel.userLocation.value

        assertNotNull(location)
        assertEquals(-12.046374, location!!.first, 0.00001)
        assertEquals(-77.042793, location.second, 0.00001)
    }
}
