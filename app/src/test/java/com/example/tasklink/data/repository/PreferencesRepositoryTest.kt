package com.example.tasklink.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferencesSerializer
import okio.FileSystem
import okio.Path.Companion.toPath

class PreferencesRepositoryTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var preferencesFile: File
    private lateinit var dataStoreScope: CoroutineScope
    private lateinit var repository: PreferencesRepository

    private lateinit var testDispatcher: TestDispatcher

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        preferencesFile = File(
            temporaryFolder.root,
            "test_preferences.preferences_pb"
        )

        repository = openRepository()
    }

    private fun openRepository(): PreferencesRepository {
        dataStoreScope = CoroutineScope(
            SupervisorJob() + testDispatcher
        )

        val storage = OkioStorage(
            fileSystem = FileSystem.SYSTEM,
            serializer = PreferencesSerializer,
            producePath = {
                preferencesFile.absolutePath.toPath()
            }
        )

        val dataStore = PreferenceDataStoreFactory.create(
            storage = storage,
            scope = dataStoreScope
        )

        return PreferencesRepository(dataStore)
    }

    private suspend fun closeDataStore() {
        if (::dataStoreScope.isInitialized) {
            dataStoreScope.coroutineContext[Job]
                ?.cancelAndJoin()
        }
    }

    @After
    fun tearDown() = runTest(testDispatcher) {
        closeDataStore()
    }

    @Test
    fun missingPreference_isEnabledByDefault() =
        runTest(testDispatcher){
        val enabled = repository.notificationsEnabled.first()

        assertTrue(enabled)
    }

    @Test
    fun preference_canBeDisabledAndEnabled() =
        runTest(testDispatcher) {
        repository.setNotificationsEnabled(false)

        assertFalse(
            repository.notificationsEnabled.first()
        )

        repository.setNotificationsEnabled(true)

        assertTrue(
            repository.notificationsEnabled.first()
        )
    }

    @Test
    fun reopeningStorage_preservesSavedPreference() =
        runTest(testDispatcher) {
        repository.setNotificationsEnabled(false)

        assertFalse(
            repository.notificationsEnabled.first()
        )

        // Termina la instancia anterior antes de abrir el mismo archivo.
        closeDataStore()

        repository = openRepository()

        assertFalse(
            repository.notificationsEnabled.first()
        )
    }
}