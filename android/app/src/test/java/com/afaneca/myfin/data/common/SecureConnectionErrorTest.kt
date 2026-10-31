package com.afaneca.myfin.data.common

import com.afaneca.myfin.data.source.InMemoryDataSource
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import java.io.IOException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

class SecureConnectionErrorTest {
    @Test fun tlsFailuresAreDistinctFromConnectivityErrorsAndKeepTheSession() = runBlocking {
        val memory = InMemoryDataSource().apply { setAuthenticated() }
        for (exception in listOf(SSLHandshakeException("Untrusted certificate"),
            SSLPeerUnverifiedException("Hostname mismatch"))) {
            val result = safeApiCall<Unit>(memory) { throw exception } as Result.Error
            assertEquals(DomainError.SecureConnection, result.error)
            assertSame(exception, result.exception)
            assertTrue(memory.observeIsAuthenticated().first())
        }
        val result = safeApiCall<Unit>(memory) { throw IOException("Offline") } as Result.Error
        assertEquals(DomainError.Network, result.error)
    }
}
