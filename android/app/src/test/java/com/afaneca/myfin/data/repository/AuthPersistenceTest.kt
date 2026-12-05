package com.afaneca.myfin.data.repository

import com.afaneca.myfin.data.source.InMemoryDataSource
import com.afaneca.myfin.data.common.SessionMutex
import com.afaneca.myfin.domain.model.SessionData
import com.afaneca.myfin.domain.common.Result
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import com.afaneca.myfin.data.source.DataStorePersistentDataSource
import com.afaneca.myfin.domain.model.BiometricCredentials
import com.afaneca.myfin.testing.FIXTURE_USERNAME
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import java.io.IOException
import com.afaneca.myfin.data.source.PersistentDataSource
import org.junit.Assert.*
import org.junit.Test

class AuthPersistenceTest {
    @Test fun cancelingSettingsAfterPersistenceCannotLeaveTheOldSessionAuthenticated() = runTest {
        val storage = DataStorePersistentDataSource(MemoryPreferences(), "https://first.invalid/")
        val saved = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        val delayed = object : PersistentDataSource by storage {
            override suspend fun setBaseApiUrl(url: String) {
                storage.setBaseApiUrl(url)
                saved.complete(Unit)
                finish.await()
            }
        }
        val memory = InMemoryDataSource().apply {
            setSessionData(SessionData(FIXTURE_USERNAME, "synthetic", "EUR", "https://first.invalid/"))
            setAuthenticated()
        }
        val repository = SettingsRepository(delayed, memory, SessionMutex())
        val change = launch { repository.setBaseApiUrl("https://second.invalid/") }
        saved.await()
        change.cancel()
        finish.complete(Unit)
        change.join()
        assertEquals("https://second.invalid/", storage.getBaseApiUrl())
        assertNull(memory.getSessionData())
        assertFalse(memory.observeIsAuthenticated().first())
    }

    @Test fun failedInstanceWritePreservesTheOriginalSessionAndCredentials() = runTest {
        val storage = DataStorePersistentDataSource(MemoryPreferences(), "https://first.invalid/")
        storage.setSavedUser(FIXTURE_USERNAME)
        val failing = object : PersistentDataSource by storage {
            override suspend fun setBaseApiUrl(url: String) { throw IOException("Synthetic storage failure") }
        }
        val memory = InMemoryDataSource().apply { setAuthenticated() }
        val result = SettingsRepository(failing, memory, SessionMutex()).setBaseApiUrl("https://second.invalid/")
        assertTrue(result is Result.Error)
        assertEquals("https://first.invalid/", storage.getBaseApiUrl())
        assertEquals(FIXTURE_USERNAME, storage.getSavedUser())
        assertTrue(memory.observeIsAuthenticated().first())
    }

    @Test fun changingInstanceClearsCredentialsAndSessionWhilePreservingAppPreferences() = runTest {
        val preferences = MemoryPreferences()
        val storage = DataStorePersistentDataSource(preferences, "https://first.invalid/")
        val memory = InMemoryDataSource()
        val repository = SettingsRepository(storage, memory, SessionMutex())
        storage.completeOnboarding("https://first.invalid/")
        storage.setUseDynamicTheme(false)
        storage.setSavedUser(FIXTURE_USERNAME)
        storage.setBiometricCredentials(BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://first.invalid/"))
        memory.setSessionData(SessionData(FIXTURE_USERNAME, "synthetic", "EUR", "https://first.invalid/"))
        memory.setAuthenticated()
        val result = repository.setBaseApiUrl("second.invalid")
        assertEquals(Result.Success(true), result)
        assertEquals("https://second.invalid/", storage.getBaseApiUrl())
        assertEquals(1L, memory.observeSessionInvalidation().first())
        assertNull(storage.getSavedUser())
        assertNull(storage.getBiometricCredentials())
        assertFalse(storage.isBiometricEnabled())
        assertNull(memory.getSessionData())
        assertFalse(memory.observeIsAuthenticated().first())
        assertFalse(storage.getUseDynamicTheme())
        assertTrue(storage.hasCompletedOnboarding())
    }

    @Test fun sameOriginDoesNotDiscardCredentialsAndInvalidOriginsDoNotChangeSettings() = runTest {
        val storage = DataStorePersistentDataSource(MemoryPreferences(), "https://first.invalid/")
        val memory = InMemoryDataSource()
        val repository = SettingsRepository(storage, memory, SessionMutex())
        val credentials = BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://first.invalid/")
        storage.setBiometricCredentials(credentials)
        storage.setSavedUser(FIXTURE_USERNAME)
        memory.setAuthenticated()
        assertEquals(Result.Success(false), repository.setBaseApiUrl("https://first.invalid:443"))
        for (url in listOf("http://second.invalid", "https://second.invalid/prefix", "https://second.invalid?x=1", "https://second.invalid/#x")) {
            assertTrue(repository.setBaseApiUrl(url) is Result.Error)
        }
        assertEquals(credentials, storage.getBiometricCredentials())
        assertEquals(FIXTURE_USERNAME, storage.getSavedUser())
        assertTrue(memory.observeIsAuthenticated().first())
    }

    @Test fun biometricCredentialsCannotBeSavedForAnotherInstance() = runTest {
        val storage = DataStorePersistentDataSource(MemoryPreferences(), "https://first.invalid/")
        storage.setBaseApiUrl("https://second.invalid/")
        try {
            storage.setBiometricCredentials(BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://first.invalid/"))
            fail("Stale biometric setup must be rejected")
        } catch (_: IllegalArgumentException) { }
        assertNull(storage.getBiometricCredentials())
        assertFalse(storage.isBiometricEnabled())
    }

    @Test fun legacyBiometricsWithoutAnOriginRequirePasswordLoginAndEnrollmentAgain() = runTest {
        val preferences = MemoryPreferences()
        preferences.data.value = androidx.datastore.preferences.core.preferencesOf(
            androidx.datastore.preferences.core.stringPreferencesKey("biometric_username") to FIXTURE_USERNAME,
            androidx.datastore.preferences.core.stringPreferencesKey("biometric_encrypted_password") to "synthetic",
            androidx.datastore.preferences.core.stringPreferencesKey("biometric_iv") to "synthetic",
            androidx.datastore.preferences.core.booleanPreferencesKey("biometric_enabled") to true,
        )
        val storage = DataStorePersistentDataSource(preferences, "https://first.invalid/")
        assertNull(storage.getBiometricCredentials())
        assertFalse(storage.isBiometricEnabled())
    }

    @Test fun preferencesRememberTheUserAndClearAllUserCredentialsOnLogout() = runTest {
        val preferences = MemoryPreferences()
        val storage = DataStorePersistentDataSource(preferences, "https://example.invalid/")
        assertFalse(storage.hasCompletedOnboarding())
        storage.completeOnboarding("https://example.invalid/")
        assertTrue(DataStorePersistentDataSource(preferences, "https://other.invalid/").hasCompletedOnboarding())
        assertNull(storage.getSavedUser())
        assertNull(storage.getBiometricCredentials())
        assertFalse(storage.isBiometricEnabled())
        storage.setBaseApiUrl("https://example.invalid/")
        storage.setUseDynamicTheme(false)
        storage.setSavedUser(FIXTURE_USERNAME)
        val credentials = BiometricCredentials(FIXTURE_USERNAME, "fixture-ciphertext", "fixture-iv", "https://example.invalid/")
        storage.setBiometricCredentials(credentials)
        assertEquals(FIXTURE_USERNAME, storage.getSavedUser())
        assertEquals(credentials, storage.getBiometricCredentials())
        assertTrue(storage.isBiometricEnabled())
        storage.clearBiometricCredentials()
        assertNull(storage.getBiometricCredentials())
        assertFalse(storage.isBiometricEnabled())
        assertEquals(FIXTURE_USERNAME, storage.getSavedUser())
        storage.setBiometricCredentials(credentials)
        storage.clearUserData()
        assertNull(storage.getSavedUser())
        assertNull(storage.getBiometricCredentials())
        assertFalse(storage.isBiometricEnabled())
        assertEquals("https://example.invalid/", storage.getBaseApiUrl())
        assertFalse(storage.getUseDynamicTheme())
        assertTrue(storage.hasCompletedOnboarding())
    }
}

/** Keep preference encoding and cleanup real while avoiding Android-only file renames on Windows. */
private class MemoryPreferences : DataStore<Preferences> {
    override val data = MutableStateFlow<Preferences>(emptyPreferences())
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        transform(data.value).also { data.value = it }
}
