package com.afaneca.myfin.data.repository

import android.app.Application
import com.afaneca.myfin.data.model.AttemptLoginResponseDto
import com.afaneca.myfin.data.source.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.*
import com.afaneca.myfin.testing.TestPersistentDataSource
import com.afaneca.myfin.testing.FIXTURE_PASSWORD
import com.afaneca.myfin.testing.FIXTURE_USERNAME
import java.lang.reflect.Proxy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class AuthRepositoryTest {
    private val network = LoginNetwork()
    private val memory = InMemoryDataSource()
    private val storage = TestPersistentDataSource()
    private val repository = AuthRepository(network, memory, storage)

    @Test fun successfulLoginMapsAndStoresSessionAndRemembersOnlyUsername() = runTest {
        val result = repository.login(FIXTURE_USERNAME, FIXTURE_PASSWORD) as Result.Success
        assertEquals(listOf(FIXTURE_USERNAME to FIXTURE_PASSWORD), network.attempts)
        assertEquals("fixture-session", result.data.sessionKey)
        assertEquals("USD", result.data.currency)
        assertEquals(SessionData(FIXTURE_USERNAME, "fixture-session", "USD"), memory.getSessionData())
        assertEquals("fixture-session", repository.getSessionKey())
        assertEquals(FIXTURE_USERNAME, repository.getUsername())
        assertEquals(FIXTURE_USERNAME, repository.getSavedUsername())
        assertTrue(memory.observeIsAuthenticated().first())
        assertNull(storage.getBiometricCredentials())
    }

    @Test fun rejectedLoginDoesNotAuthenticateOrPersistTheAttempt() = runTest {
        network.result = Result.Error(DomainError.Unauthorized)
        assertEquals(Result.Error(DomainError.Unauthorized), repository.login(FIXTURE_USERNAME, FIXTURE_PASSWORD))
        assertNull(repository.getSessionKey())
        assertNull(repository.getUsername())
        assertNull(repository.getSavedUsername())
        assertFalse(memory.observeIsAuthenticated().first())
    }

    @Test fun networkFailurePreservesThePreviouslyRememberedUser() = runTest {
        storage.setSavedUser("previous-user")
        network.result = Result.Error(DomainError.Network)
        assertEquals(Result.Error(DomainError.Network), repository.login(FIXTURE_USERNAME, FIXTURE_PASSWORD))
        assertEquals("previous-user", repository.getSavedUsername())
        assertFalse(memory.observeIsAuthenticated().first())
        assertNull(memory.getSessionData())
    }

    @Test fun logoutClearsSessionBalancesAndBiometricsButKeepsAppSettings() = runTest {
        repository.login(FIXTURE_USERNAME, FIXTURE_PASSWORD)
        memory.setBalanceDigest(BalanceDigest(netWorth = "123.45".toBigDecimal()))
        storage.setBaseApiUrl("https://example.invalid/")
        storage.setUseDynamicTheme(false)
        storage.setBiometricCredentials(BiometricCredentials(FIXTURE_USERNAME, "fixture-ciphertext", "fixture-iv"))
        repository.logout()
        assertNull(repository.getSessionKey())
        assertNull(repository.getUsername())
        assertNull(repository.getSavedUsername())
        assertFalse(memory.observeIsAuthenticated().first())
        assertEquals(BalanceDigest(), memory.observeBalanceDigest().first())
        assertNull(storage.getBiometricCredentials())
        assertFalse(storage.isBiometricEnabled())
        assertEquals("https://example.invalid/", storage.getBaseApiUrl())
        assertFalse(storage.getUseDynamicTheme())
        repository.logout()
        assertNull(memory.getSessionData())
    }

    private class LoginNetwork : NetworkDataSource by unusedEndpoints() {
        val attempts = mutableListOf<Pair<String, String>>()
        var result: Result<AttemptLoginResponseDto, DomainError> = Result.Success(
            AttemptLoginResponseDto("fixture-session", FIXTURE_USERNAME, 0, emptyList(), "USD"))
        override suspend fun attemptLogin(username: String, password: String): Result<AttemptLoginResponseDto, DomainError> {
            attempts += username to password
            return result
        }
    }
}

private fun unusedEndpoints(): NetworkDataSource = Proxy.newProxyInstance(
    NetworkDataSource::class.java.classLoader, arrayOf(NetworkDataSource::class.java),
) { _, method, _ -> error("Unexpected endpoint: ${method.name}") } as NetworkDataSource
