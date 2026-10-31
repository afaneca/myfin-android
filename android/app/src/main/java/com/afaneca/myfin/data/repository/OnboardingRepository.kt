package com.afaneca.myfin.data.repository

import com.afaneca.myfin.data.source.InstanceNetworkDataSource
import com.afaneca.myfin.data.source.PersistentDataSource
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.OnboardingGateway
import java.io.IOException
import javax.inject.Inject

class OnboardingRepository @Inject constructor(
    private val persistentDataSource: PersistentDataSource,
    private val networkDataSource: InstanceNetworkDataSource,
) : OnboardingGateway {
    override suspend fun hasCompletedOnboarding(): Boolean = try {
        persistentDataSource.hasCompletedOnboarding()
    } catch (error: IOException) {
        false
    }

    override suspend fun checkInstance(url: String) = networkDataSource.checkInstance(url)

    override suspend fun completeOnboarding(url: String): Result<Unit, DomainError> = try {
        persistentDataSource.completeOnboarding(url)
        Result.Success(Unit)
    } catch (error: IOException) {
        Result.Error(DomainError.Unknown)
    }
}
