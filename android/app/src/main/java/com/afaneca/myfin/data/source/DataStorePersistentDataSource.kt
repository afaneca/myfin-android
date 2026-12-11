package com.afaneca.myfin.data.source

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.BiometricCredentials
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class DataStorePersistentDataSource internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val defaultBaseApiUrl: String,
) : PersistentDataSource {
    @Inject constructor(@ApplicationContext context: Context) : this(
        context.settingsDataStore,
        context.getString(R.string.default_api_base_url),
    )

    private val defaultUseDynamicTheme = true

    private object PreferencesKeys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val BASE_API_URL = stringPreferencesKey("base_api_url")
        val USE_DYNAMIC_THEME = booleanPreferencesKey("use_dynamic_theme")
        val BIOMETRIC_USERNAME = stringPreferencesKey("biometric_username")
        val BIOMETRIC_ENCRYPTED_PASSWORD = stringPreferencesKey("biometric_encrypted_password")
        val BIOMETRIC_IV = stringPreferencesKey("biometric_iv")
        val BIOMETRIC_BASE_API_URL = stringPreferencesKey("biometric_base_api_url")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val SAVED_USER = stringPreferencesKey("saved_user")
    }

    override suspend fun hasCompletedOnboarding(): Boolean =
        dataStore.data.firstOrNull()?.get(PreferencesKeys.ONBOARDING_COMPLETED) ?: false

    override suspend fun completeOnboarding(baseApiUrl: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.BASE_API_URL] = baseApiUrl
            preferences[PreferencesKeys.ONBOARDING_COMPLETED] = true
        }
    }

    override suspend fun getBaseApiUrl(): String {
            val storedValue = dataStore.data
                .firstOrNull()?.get(PreferencesKeys.BASE_API_URL) ?: defaultBaseApiUrl
            return storedValue
    }


    override suspend fun setBaseApiUrl(url: String) {
        dataStore.edit { preferences ->
            val previous = preferences[PreferencesKeys.BASE_API_URL] ?: defaultBaseApiUrl
            if (previous.toHttpUrlOrNull() != url.toHttpUrlOrNull()) clearUserData(preferences)
            preferences[PreferencesKeys.BASE_API_URL] = url
        }
    }

    override suspend fun getUseDynamicTheme(): Boolean =
        dataStore.data
            .firstOrNull()?.get(PreferencesKeys.USE_DYNAMIC_THEME) ?: defaultUseDynamicTheme

    override suspend fun setUseDynamicTheme(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.USE_DYNAMIC_THEME] = enabled
        }
    }

    override fun observeUseDynamicTheme(): Flow<Boolean> = dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.USE_DYNAMIC_THEME] ?: defaultUseDynamicTheme
        }

    override suspend fun getBiometricCredentials(): BiometricCredentials? {
        val preferences = dataStore.data.firstOrNull()
        val username = preferences?.get(PreferencesKeys.BIOMETRIC_USERNAME)
        val encryptedPassword = preferences?.get(PreferencesKeys.BIOMETRIC_ENCRYPTED_PASSWORD)
        val iv = preferences?.get(PreferencesKeys.BIOMETRIC_IV)
        val origin = preferences?.get(PreferencesKeys.BIOMETRIC_BASE_API_URL)
        val currentOrigin = preferences?.get(PreferencesKeys.BASE_API_URL) ?: defaultBaseApiUrl
        if (origin == null || origin.toHttpUrlOrNull() != currentOrigin.toHttpUrlOrNull()) return null

        return if (username != null && encryptedPassword != null && iv != null) {
            BiometricCredentials(
                username = username,
                encryptedPassword = encryptedPassword,
                initializationVector = iv,
                baseApiUrl = origin
            )
        } else {
            null
        }
    }

    override suspend fun setBiometricCredentials(credentials: BiometricCredentials) {
        dataStore.edit { preferences ->
            val currentOrigin = preferences[PreferencesKeys.BASE_API_URL] ?: defaultBaseApiUrl
            require(credentials.baseApiUrl != null &&
                credentials.baseApiUrl.toHttpUrlOrNull() == currentOrigin.toHttpUrlOrNull())
            preferences[PreferencesKeys.BIOMETRIC_BASE_API_URL] = currentOrigin
            preferences[PreferencesKeys.BIOMETRIC_USERNAME] = credentials.username
            preferences[PreferencesKeys.BIOMETRIC_ENCRYPTED_PASSWORD] = credentials.encryptedPassword
            preferences[PreferencesKeys.BIOMETRIC_IV] = credentials.initializationVector
            preferences[PreferencesKeys.BIOMETRIC_ENABLED] = true
        }
    }

    override suspend fun isBiometricEnabled(): Boolean {
        return getBiometricCredentials() != null &&
            dataStore.data.firstOrNull()?.get(PreferencesKeys.BIOMETRIC_ENABLED) == true
    }

    override suspend fun clearBiometricCredentials() {
        dataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.BIOMETRIC_BASE_API_URL)
            preferences.remove(PreferencesKeys.BIOMETRIC_USERNAME)
            preferences.remove(PreferencesKeys.BIOMETRIC_ENCRYPTED_PASSWORD)
            preferences.remove(PreferencesKeys.BIOMETRIC_IV)
            preferences.remove(PreferencesKeys.BIOMETRIC_ENABLED)
        }
    }

    override suspend fun getSavedUser(): String? {
        return dataStore.data
            .firstOrNull()?.get(PreferencesKeys.SAVED_USER)
    }

    override suspend fun setSavedUser(username: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.SAVED_USER] = username
        }
    }

    override suspend fun clearUserData() {
        dataStore.edit { clearUserData(it) }
    }

    private fun clearUserData(preferences: MutablePreferences) {
        preferences.remove(PreferencesKeys.SAVED_USER)
        preferences.remove(PreferencesKeys.BIOMETRIC_BASE_API_URL)
        preferences.remove(PreferencesKeys.BIOMETRIC_USERNAME)
        preferences.remove(PreferencesKeys.BIOMETRIC_ENCRYPTED_PASSWORD)
        preferences.remove(PreferencesKeys.BIOMETRIC_IV)
        preferences.remove(PreferencesKeys.BIOMETRIC_ENABLED)
    }

    override suspend fun getFavoriteCategoryIds(userKey: String): Set<Int> =
        dataStore.data.firstOrNull()
            ?.get(favoriteCategoriesKey(userKey))
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            .orEmpty()

    override suspend fun setFavoriteCategoryIds(userKey: String, categoryIds: Set<Int>) {
        dataStore.edit { preferences ->
            val key = favoriteCategoriesKey(userKey)
            if (categoryIds.isEmpty()) {
                preferences.remove(key)
            } else {
                preferences[key] = categoryIds.map { it.toString() }.toSet()
            }
        }
    }

    /** Favorites are a device-local convenience, kept per instance and user across sessions. */
    private fun favoriteCategoriesKey(userKey: String) =
        stringSetPreferencesKey("favorite_categories_$userKey")
}
