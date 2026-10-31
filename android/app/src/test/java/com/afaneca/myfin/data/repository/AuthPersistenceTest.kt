package com.afaneca.myfin.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import com.afaneca.myfin.data.source.DataStorePersistentDataSource
import com.afaneca.myfin.domain.model.BiometricCredentials
import com.afaneca.myfin.testing.FIXTURE_USERNAME
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AuthPersistenceTest {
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
        val credentials = BiometricCredentials(FIXTURE_USERNAME, "fixture-ciphertext", "fixture-iv")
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
