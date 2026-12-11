package com.afaneca.myfin.data.source

import com.afaneca.myfin.domain.model.BiometricCredentials
import kotlinx.coroutines.flow.Flow

interface PersistentDataSource {
    suspend fun hasCompletedOnboarding(): Boolean
    suspend fun completeOnboarding(baseApiUrl: String)

    suspend fun getBaseApiUrl(): String
    suspend fun setBaseApiUrl(url: String)

    suspend fun getUseDynamicTheme(): Boolean
    suspend fun setUseDynamicTheme(enabled: Boolean)
    fun observeUseDynamicTheme(): Flow<Boolean>

    suspend fun getBiometricCredentials(): BiometricCredentials?
    suspend fun setBiometricCredentials(credentials: BiometricCredentials)
    suspend fun isBiometricEnabled(): Boolean
    suspend fun clearBiometricCredentials()

    suspend fun getSavedUser(): String?
    suspend fun setSavedUser(username: String)

    suspend fun clearUserData()

    /** Favorite category ids of one user, kept on this device only. */
    suspend fun getFavoriteCategoryIds(userKey: String): Set<Int>
    suspend fun setFavoriteCategoryIds(userKey: String, categoryIds: Set<Int>)
}
