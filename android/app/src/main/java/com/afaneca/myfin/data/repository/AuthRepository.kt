package com.afaneca.myfin.data.repository

import com.afaneca.myfin.data.model.toDomain
import com.afaneca.myfin.data.source.NetworkDataSource
import com.afaneca.myfin.data.source.PersistentDataSource
import com.afaneca.myfin.data.source.TransientDataSource
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.LoginResult
import com.afaneca.myfin.domain.repository.AuthGateway
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.common.map
import com.afaneca.myfin.domain.model.SessionData
import com.afaneca.myfin.data.common.SessionMutex
import com.afaneca.myfin.domain.usecase.CompleteOnboardingUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val networkDataSource: NetworkDataSource,
    private val transientDataSource: TransientDataSource,
    private val persistentDataSource: PersistentDataSource,
    private val sessionMutex: SessionMutex,
) : AuthGateway {

    override suspend fun login(
        username: String,
        password: String,
        expectedBaseApiUrl: String?,
    ): Result<LoginResult, DomainError> {
        val (origin, version) = sessionMutex.mutex.withLock {
            val origin = CompleteOnboardingUseCase.normalizeUrl(persistentDataSource.getBaseApiUrl())
                ?: return Result.Error(DomainError.InvalidFormat)
            if (expectedBaseApiUrl != null &&
                CompleteOnboardingUseCase.normalizeUrl(expectedBaseApiUrl) != origin) {
                return Result.Error(DomainError.Unauthorized)
            }
            origin to transientDataSource.sessionVersion
        }
        val response = networkDataSource.attemptLogin(username, password, origin)
        val data = when (response) {
            is Result.Error -> response
            is Result.Success -> {
                if (response.data.sessionKey.isNullOrBlank() || response.data.username.isNullOrBlank()) {
                    Result.Error(DomainError.InvalidFormat)
                } else response.map { it.toDomain() }
            }
        }
        return sessionMutex.mutex.withLock {
            if (transientDataSource.sessionVersion != version ||
                CompleteOnboardingUseCase.normalizeUrl(persistentDataSource.getBaseApiUrl()) != origin) {
                throw CancellationException("Instance or session changed during login")
            }
            if (data is Result.Success) {
                val login = data.data
                persistentDataSource.setSavedUser(username)
                synchronized(transientDataSource) {
                    if (transientDataSource.sessionVersion != version) {
                        throw CancellationException("Session changed while saving login")
                    }
                    transientDataSource.setSessionData(SessionData(
                        username = login.username,
                        sessionKey = login.sessionKey,
                        currency = login.currency,
                        baseApiUrl = origin,
                        annualPlanningEnabled = login.annualPlanningEnabled,
                    ))
                    transientDataSource.setAuthenticated()
                    Result.Success(login.copy(sessionVersion = transientDataSource.sessionVersion))
                }
            } else data
        }
    }

    override fun getSessionKey(): String? {
        return transientDataSource.getSessionData()?.sessionKey
    }

    override fun getUsername(): String? {
        return transientDataSource.getSessionData()?.username
    }

    override suspend fun getSavedUsername(): String? {
        return persistentDataSource.getSavedUser()
    }

    override suspend fun logout() {
        sessionMutex.mutex.withLock {
            withContext(NonCancellable) {
                transientDataSource.clearUserData()
                persistentDataSource.clearUserData()
            }
        }
    }
}
