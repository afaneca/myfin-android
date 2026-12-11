package com.afaneca.myfin.data.source

import com.afaneca.myfin.domain.model.BalanceDigest
import com.afaneca.myfin.domain.model.SessionData
import com.afaneca.myfin.domain.model.BiometricSetupCredentials
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-memory data source for temporary, non-persistent data.
 * Data is lost when the application is terminated.
 */
interface TransientDataSource {
    val sessionVersion: Long
    fun invalidateSession(version: Long)
    fun prepareBiometricSetup(username: String, password: String, expectedSessionVersion: Long): Boolean
    fun takeBiometricSetup(): BiometricSetupCredentials?
    fun setBalanceDigest(balanceDigest: BalanceDigest, expectedSessionVersion: Long): Boolean
    fun observeBalanceDigest(): Flow<BalanceDigest>
    fun setSessionData(data: SessionData)
    fun getSessionData(): SessionData?
    /** Updates the annual planning flag of the current session without starting a new one. */
    fun setAnnualPlanningEnabled(enabled: Boolean, expectedSessionVersion: Long): Boolean
    fun observeSessionInvalidation(): Flow<Long>
    fun observeIsAuthenticated(): Flow<Boolean>
    fun setUnauthenticated()
    fun setAuthenticated()
    fun clearUserData()
}

@Singleton
class InMemoryDataSource @Inject constructor() : TransientDataSource {
    private val _balanceDigest = MutableStateFlow(BalanceDigest())
    private val _isAuthenticated = MutableStateFlow(false)
    private val invalidation = MutableStateFlow(0L)
    private val version = AtomicLong()
    @get:Synchronized
    override val sessionVersion: Long get() = version.get()
    @Volatile private var sessionData: SessionData? = null
    private var biometricSetup: BiometricSetupCredentials? = null

    @Synchronized
    override fun prepareBiometricSetup(username: String, password: String, expectedSessionVersion: Long): Boolean {
        if (sessionVersion != expectedSessionVersion || !_isAuthenticated.value ||
            sessionData?.username != username || password.isBlank()) return false
        biometricSetup = BiometricSetupCredentials(username, password, expectedSessionVersion)
        return true
    }

    @Synchronized
    override fun takeBiometricSetup(): BiometricSetupCredentials? {
        val pending = biometricSetup
        biometricSetup = null
        return pending?.takeIf { it.sessionVersion == sessionVersion && sessionData?.username == it.username }
    }

    @Synchronized
    override fun invalidateSession(version: Long) {
        if (sessionVersion == version) clearUserData()
    }

    @Synchronized
    override fun setBalanceDigest(balanceDigest: BalanceDigest, expectedSessionVersion: Long): Boolean {
        if (sessionVersion != expectedSessionVersion || sessionData == null) return false
        _balanceDigest.value = balanceDigest
        return true
    }

    override fun observeBalanceDigest(): Flow<BalanceDigest> {
        return _balanceDigest.asStateFlow()
    }

    @Synchronized
    override fun setSessionData(data: SessionData) {
        version.incrementAndGet()
        biometricSetup = null
        sessionData = data
    }

    override fun getSessionData(): SessionData? {
        return sessionData
    }

    @Synchronized
    override fun setAnnualPlanningEnabled(enabled: Boolean, expectedSessionVersion: Long): Boolean {
        val current = sessionData ?: return false
        if (sessionVersion != expectedSessionVersion) return false
        sessionData = current.copy(annualPlanningEnabled = enabled)
        return true
    }

    override fun observeSessionInvalidation(): Flow<Long> = invalidation.asStateFlow()

    override fun observeIsAuthenticated(): Flow<Boolean> {
        return _isAuthenticated.asStateFlow()
    }

    override fun setUnauthenticated() {
        clearUserData()
    }

    override fun setAuthenticated() {
        _isAuthenticated.value = true
    }

    @Synchronized
    override fun clearUserData() {
        version.incrementAndGet()
        sessionData = null
        biometricSetup = null
        invalidation.value++
        _balanceDigest.value = BalanceDigest()
        _isAuthenticated.value = false
    }
}

