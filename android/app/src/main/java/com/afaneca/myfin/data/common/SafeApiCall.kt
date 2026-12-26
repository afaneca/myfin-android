package com.afaneca.myfin.data.common

import com.afaneca.myfin.data.source.TransientDataSource
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.data.network.ApiSession
import kotlinx.coroutines.asContextElement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException

/**
 * A utility function that wraps a network API call in a try-catch block and ensures it runs on the IO dispatcher.
 * It translates raw exceptions into a structured [DomainError].
 *
 * When a 401 (Unauthorized) error is detected, it automatically updates the global authentication state
 * which triggers a logout and redirect in the MainViewModel.
 *
 * @param T The type of the successful response data.
 * @param transientDataSource The transient data source managing in-memory state.
 * @param invalidateSessionOnUnauthorized Set to false for the login request, where a 401 only means
 *   the username or password is wrong and there is no session to end.
 * @param apiCall The suspend lambda function representing the network call.
 * @return A [Result] wrapper containing either the success data [T] or a [DomainError].
 */
suspend fun <T> safeApiCall(
    transientDataSource: TransientDataSource,
    invalidateSessionOnUnauthorized: Boolean = true,
    apiCall: suspend () -> T,
): Result<T, DomainError> {
    val session = ApiSession(transientDataSource.sessionVersion, transientDataSource.getSessionData())
    val version = session.version
    return withContext(Dispatchers.IO + ApiSession.current.asContextElement(session)) {
        val requestContext = coroutineContext
        fun ensureCurrentSession() {
            requestContext.ensureActive()
            if (version != transientDataSource.sessionVersion) {
                throw CancellationException("Session changed during request")
            }
        }
        try {
            ensureCurrentSession()
            val result = apiCall()
            ensureCurrentSession()
            Result.Success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            ensureCurrentSession()
            val error = when (e.code()) {
                401, 403 -> {
                    if (invalidateSessionOnUnauthorized) transientDataSource.invalidateSession(version)
                    DomainError.Unauthorized
                }
                409 -> DomainError.Conflict
                in 500..599 -> DomainError.ServerError
                else -> DomainError.Unknown
            }
            Result.Error(error = error, exception = e)
        } catch (e: SSLHandshakeException) {
            ensureCurrentSession()
            Result.Error(error = DomainError.SecureConnection, exception = e)
        } catch (e: SSLPeerUnverifiedException) {
            ensureCurrentSession()
            Result.Error(error = DomainError.SecureConnection, exception = e)
        } catch (e: IOException) {
            ensureCurrentSession()
            Result.Error(error = DomainError.Network, exception = e)
        } catch (e: Exception) {
            ensureCurrentSession()
            Result.Error(error = DomainError.Unknown, exception = e)
        }
    }
}
