package com.afaneca.myfin.testing

import com.afaneca.myfin.data.source.PersistentDataSource
import com.afaneca.myfin.domain.model.BiometricCredentials
import kotlinx.coroutines.flow.MutableStateFlow

class TestPersistentDataSource : PersistentDataSource {
    private var completed = false
    override suspend fun hasCompletedOnboarding() = completed
    override suspend fun completeOnboarding(baseApiUrl: String) { baseUrl = baseApiUrl; completed = true }
    private var baseUrl = "https://example.invalid/"
    private val dynamicTheme = MutableStateFlow(true)
    private var savedUser: String? = null
    private var credentials: BiometricCredentials? = null
    override suspend fun getBaseApiUrl() = baseUrl
    override suspend fun setBaseApiUrl(url: String) { baseUrl = url }
    override suspend fun getUseDynamicTheme() = dynamicTheme.value
    override suspend fun setUseDynamicTheme(enabled: Boolean) { dynamicTheme.value = enabled }
    override fun observeUseDynamicTheme() = dynamicTheme
    override suspend fun getBiometricCredentials() = credentials
    override suspend fun setBiometricCredentials(credentials: BiometricCredentials) { this.credentials = credentials }
    override suspend fun isBiometricEnabled() = credentials != null
    override suspend fun clearBiometricCredentials() { credentials = null }
    override suspend fun getSavedUser() = savedUser
    override suspend fun setSavedUser(username: String) { savedUser = username }
    override suspend fun clearUserData() { savedUser = null; credentials = null }
    private val favorites = mutableMapOf<String, Set<Int>>()
    override suspend fun getFavoriteCategoryIds(userKey: String) = favorites[userKey].orEmpty()
    override suspend fun setFavoriteCategoryIds(userKey: String, categoryIds: Set<Int>) {
        favorites[userKey] = categoryIds
    }
}
