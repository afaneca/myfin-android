package com.afaneca.myfin.data.repository

import android.app.Application
import com.afaneca.myfin.data.common.SessionMutex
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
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
    private val sessionMutex = SessionMutex()
    private val repository = AuthRepository(network, memory, storage, sessionMutex)

    @Test fun malformedSuccessfulLoginNeverCreatesASessionOrRemembersTheUser() = runTest {
        for (dto in listOf(
            AttemptLoginResponseDto(null, null, null, null, null),
            AttemptLoginResponseDto("", FIXTURE_USERNAME, 0, emptyList(), "EUR"),
            AttemptLoginResponseDto("   ", FIXTURE_USERNAME, 0, emptyList(), "EUR"),
            AttemptLoginResponseDto("synthetic-session", null, 0, emptyList(), "EUR"),
            AttemptLoginResponseDto("synthetic-session", "   ", 0, emptyList(), "EUR"),
        )) {
            network.result = Result.Success(dto)
            assertEquals(Result.Error(DomainError.InvalidFormat), repository.login(FIXTURE_USERNAME, FIXTURE_PASSWORD))
            assertNull(memory.getSessionData())
            assertNull(storage.getSavedUser())
            assertFalse(memory.observeIsAuthenticated().first())
        }
    }

    @Test fun savedPasswordForAnotherOriginNeverReachesTheNetwork() = runTest {
        assertTrue(repository.login(FIXTURE_USERNAME, FIXTURE_PASSWORD, "https://other.invalid/") is Result.Error)
        assertTrue(network.attempts.isEmpty())
        assertNull(memory.getSessionData())
    }

    @Test fun loginCompletingAfterInstanceChangeCannotRestoreTheOldSession() = runTest {
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        network.beforeLogin = { started.complete(Unit); finish.await() }
        val login = async { repository.login(FIXTURE_USERNAME, FIXTURE_PASSWORD) }
        started.await()
        val settings = SettingsRepository(storage, memory, sessionMutex)
        settings.setBaseApiUrl("https://second.invalid/")
        finish.complete(Unit)
        try { login.await(); fail("Old login must be discarded") } catch (_: CancellationException) { }
        assertEquals(listOf("https://example.invalid/"), network.origins)
        assertNull(memory.getSessionData())
        assertNull(storage.getSavedUser())
        assertFalse(memory.observeIsAuthenticated().first())
    }

    @Test fun loginCompletingAfterLogoutCannotAuthenticateAgain() = runTest {
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        network.beforeLogin = { started.complete(Unit); finish.await() }
        val login = async { repository.login(FIXTURE_USERNAME, FIXTURE_PASSWORD) }
        started.await()
        repository.logout()
        finish.complete(Unit)
        try { login.await(); fail("Canceled session must stay logged out") } catch (_: CancellationException) { }
        assertNull(memory.getSessionData())
        assertNull(storage.getSavedUser())
    }

    @Test fun successfulLoginMapsAndStoresSessionAndRemembersOnlyUsername() = runTest {
        val result = repository.login(FIXTURE_USERNAME, FIXTURE_PASSWORD) as Result.Success
        assertEquals(listOf(FIXTURE_USERNAME to FIXTURE_PASSWORD), network.attempts)
        assertEquals("fixture-session", result.data.sessionKey)
        assertEquals(memory.sessionVersion, result.data.sessionVersion)
        assertEquals("USD", result.data.currency)
        assertEquals(SessionData(FIXTURE_USERNAME, "fixture-session", "USD", "https://example.invalid/"), memory.getSessionData())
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
        memory.setBalanceDigest(BalanceDigest(netWorth = "123.45".toBigDecimal()), memory.sessionVersion)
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
        val origins = mutableListOf<String>()
        var beforeLogin: suspend () -> Unit = {}
        var result: Result<AttemptLoginResponseDto, DomainError> = Result.Success(
            AttemptLoginResponseDto("fixture-session", FIXTURE_USERNAME, 0, emptyList(), "USD"))
        override suspend fun attemptLogin(username: String, password: String, baseApiUrl: String): Result<AttemptLoginResponseDto, DomainError> {
            attempts += username to password
            origins += baseApiUrl
            beforeLogin()
            return result
        }
    }
}

private fun unusedEndpoints(): NetworkDataSource = Proxy.newProxyInstance(
    NetworkDataSource::class.java.classLoader, arrayOf(NetworkDataSource::class.java),
) { _, method, _ -> error("Unexpected endpoint: ${method.name}") } as NetworkDataSource
