package com.afaneca.myfin.data.common

import com.afaneca.myfin.data.source.InMemoryDataSource
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.SessionData
import com.afaneca.myfin.domain.model.BalanceDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class SessionResponseTest {
    @Test fun currentUnauthorizedResponseClearsCredentialsAndFinancialMemory() = runBlocking {
        val memory = InMemoryDataSource().apply {
            setSessionData(SessionData("synthetic", "synthetic", "EUR", "https://first.invalid/"))
            setAuthenticated()
            setBalanceDigest(BalanceDigest(netWorth = 10.toBigDecimal()), sessionVersion)
        }
        val result = safeApiCall<Unit>(memory) { throw unauthorized() } as Result.Error
        assertEquals(DomainError.Unauthorized, result.error)
        assertNull(memory.getSessionData())
        assertFalse(memory.observeIsAuthenticated().first())
        assertEquals(BalanceDigest(), memory.observeBalanceDigest().first())
    }

    @Test fun lateUnauthorizedResponseDoesNotLogOutANewerSession() = runBlocking {
        val memory = InMemoryDataSource()
        val newer = SessionData("new-user", "synthetic", "EUR", "https://second.invalid/")
        try {
            safeApiCall<Unit>(memory) {
                memory.setSessionData(newer)
                memory.setAuthenticated()
                throw unauthorized()
            }
            fail("Stale response should be discarded")
        } catch (_: CancellationException) { }
        assertEquals(newer, memory.getSessionData())
        assertTrue(memory.observeIsAuthenticated().first())
    }

    @Test fun lateSuccessCannotPublishDataAfterLogout() = runBlocking {
        val memory = InMemoryDataSource()
        try {
            safeApiCall(memory) { memory.clearUserData(); "previous-user-data" }
            fail("Stale success should be discarded")
        } catch (_: CancellationException) { }
    }

    @Test fun callerCancellationIsNotConvertedIntoADomainError() = runBlocking {
        val cancellation = CancellationException("Synthetic cancellation")
        try {
            safeApiCall<Unit>(InMemoryDataSource()) { throw cancellation }
            fail("Cancellation must propagate")
        } catch (caught: CancellationException) { assertEquals(cancellation.message, caught.message) }
    }

    private fun unauthorized() = HttpException(Response.error<Unit>(401, "".toResponseBody()))
}
