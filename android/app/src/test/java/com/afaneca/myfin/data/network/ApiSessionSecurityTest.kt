package com.afaneca.myfin.data.network

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.afaneca.myfin.data.source.InMemoryDataSource
import com.afaneca.myfin.data.common.safeApiCall
import kotlinx.coroutines.CancellationException
import com.afaneca.myfin.di.AuthHeaderInterceptor
import com.afaneca.myfin.di.NetworkModule
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.SessionData
import com.afaneca.myfin.domain.repository.SettingsGateway
import com.afaneca.myfin.testing.FakeSettings
import java.io.Closeable
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import okhttp3.ResponseBody
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import retrofit2.HttpException
import retrofit2.http.GET

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class ApiSessionSecurityTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val memory = InMemoryDataSource()

    @Test fun debugRequestsDoNotLogPasswordsSessionTokensOrFinancialBodies() = runBlocking {
        ShadowLog.clear()
        val password = "synthetic-log-password"
        val webToken = "synthetic-web-token"
        val mobileToken = "synthetic-mobile-token"
        val financial = "synthetic-financial-body"
        val response = """{"sessionkey":"$webToken","sessionkey_mobile":"$mobileToken","username":"synthetic-user","accounts":[],"currency":"EUR"}"""
        val login = Server(200, body = response).use { origin ->
            val api = NetworkModule.provideRetrofit(context, client(origin.url), NetworkModule.provideMoshi(), memory)
                .create(MyFinApiServices::class.java)
            val result = api.attemptLogin("synthetic-user", password, origin.url.toHttpUrl())
            val headers = origin.received.get(5, TimeUnit.SECONDS)
            assertTrue(headers.any { it.equals("mobile: true", ignoreCase = true) })
            assertEquals(mobileToken, result.sessionKey)
            result
        }
        Server(200, body = financial).use { origin ->
            memory.setSessionData(SessionData("synthetic-user", checkNotNull(login.sessionKey), "EUR", origin.url))
            val api = NetworkModule.provideRetrofit(context, client(origin.url), NetworkModule.provideMoshi(), memory)
                .create(ProbeService::class.java)
            api.protectedData().use { assertEquals(financial, it.string()) }
            val headers = origin.received.get(5, TimeUnit.SECONDS)
            assertTrue(headers.any { it.equals("mobile: true", ignoreCase = true) })
            assertTrue(headers.any { it.equals("sessionkey: $mobileToken", ignoreCase = true) })
        }
        val logs = ShadowLog.getLogs().joinToString("\n") { it.msg }
        for (secret in listOf(password, webToken, mobileToken, financial)) assertFalse(logs.contains(secret))
    }

    @Test fun authenticatedRedirectDoesNotSendSessionHeadersToAnotherOrigin() = runBlocking {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { target ->
            target.soTimeout = 200
            Server(302, "Location: http://127.0.0.1:${target.localPort}/\r\n").use { origin ->
                memory.setSessionData(SessionData("synthetic-user", "synthetic-session", "EUR", origin.url))
                memory.setAuthenticated()
                val retrofit = NetworkModule.provideRetrofit(context, client(origin.url), NetworkModule.provideMoshi(), memory)
                try {
                    retrofit.create(ProbeService::class.java).protectedData()
                    fail("Redirect must be rejected")
                } catch (error: HttpException) { assertEquals(302, error.code()) }
                val headers = origin.received.get(5, TimeUnit.SECONDS)
                assertTrue(headers.any { it.equals("sessionkey: synthetic-session", ignoreCase = true) })
                assertNoConnection(target)
            }
        }
    }

    @Test fun loginRedirectNeverForwardsPasswordBodyOrExistingSession() = runBlocking {
        for (code in listOf(301, 302, 303, 307, 308)) {
            ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { target ->
                target.soTimeout = 200
                Server(code, "Location: http://127.0.0.1:${target.localPort}/\r\n").use { origin ->
                    memory.setSessionData(SessionData("previous-user", "synthetic-session", "EUR", origin.url))
                    val api = NetworkModule.provideRetrofit(context, client(origin.url), NetworkModule.provideMoshi(), memory)
                        .create(MyFinApiServices::class.java)
                    try {
                        api.attemptLogin("synthetic-user", "synthetic-password", origin.url.toHttpUrl())
                        fail("Login redirect must be rejected")
                    } catch (error: HttpException) { assertEquals(code, error.code()) }
                    val headers = origin.received.get(5, TimeUnit.SECONDS)
                    assertFalse(headers.any { it.startsWith("sessionkey:", ignoreCase = true) })
                    assertFalse(headers.any { it.startsWith("authusername:", ignoreCase = true) })
                    assertNoConnection(target)
                }
            }
        }
    }

    @Test fun sessionForAnotherOriginCannotBeAttachedToARequest() = runBlocking {
        Server(200).use { target ->
            memory.setSessionData(SessionData("synthetic-user", "synthetic-session", "EUR", "https://first.invalid/"))
            val api = NetworkModule.provideRetrofit(context, client(target.url), NetworkModule.provideMoshi(), memory)
                .create(ProbeService::class.java)
            try { api.protectedData(); fail("Origin mismatch must reject request") } catch (_: IOException) { }
            assertFalse(target.received.isDone)
        }
    }

    @Test fun loginPreparedForAnotherInstanceNeverSendsThePassword() = runBlocking {
        Server(200).use { target ->
            val api = NetworkModule.provideRetrofit(context, client(target.url), NetworkModule.provideMoshi(), memory)
                .create(MyFinApiServices::class.java)
            try {
                api.attemptLogin("synthetic-user", "synthetic-password", "https://first.invalid/".toHttpUrl())
                fail("Origin mismatch must reject login")
            } catch (_: IOException) { }
            assertFalse(target.received.isDone)
        }
    }

    @Test fun requestStartedInAnOldCoroutineCannotBindToANewerUserSession() = runBlocking {
        Server(200).use { target ->
            memory.setSessionData(SessionData("old-user", "synthetic-session", "EUR", target.url))
            val api = NetworkModule.provideRetrofit(context, client(target.url), NetworkModule.provideMoshi(), memory)
                .create(ProbeService::class.java)
            try {
                safeApiCall(memory) {
                    memory.clearUserData()
                    memory.setSessionData(SessionData("new-user", "synthetic-session", "EUR", target.url))
                    memory.setAuthenticated()
                    api.protectedData()
                }
                fail("Old operation must be canceled before sending")
            } catch (_: CancellationException) { }
            assertFalse(target.received.isDone)
            assertEquals("new-user", memory.getSessionData()?.username)
        }
    }

    @Test fun queuedRequestCannotAcquireCredentialsFromANewerSession() {
        Server(200).use { target ->
            val snapshot = ApiSession(memory.sessionVersion, memory.getSessionData())
            val request = Request.Builder().url(target.url).tag(ApiSession::class.java, snapshot).build()
            memory.setSessionData(SessionData("new-user", "synthetic-session", "EUR", target.url))
            try { client(target.url).newCall(request).execute(); fail("Obsolete request must be rejected") }
            catch (_: IOException) { }
            assertFalse(target.received.isDone)
        }
    }

    private fun client(url: String) = NetworkModule.provideOkHttpClient(
        object : SettingsGateway by FakeSettings() {
            override suspend fun getBaseApiUrl() = Result.Success(url.toHttpUrl())
        }, AuthHeaderInterceptor(memory))

    private fun assertNoConnection(socket: ServerSocket) {
        try { socket.accept().close(); fail("Redirect target received a connection") }
        catch (_: SocketTimeoutException) { }
    }

    interface ProbeService { @GET("protected") suspend fun protectedData(): ResponseBody }

    private class Server(code: Int, extraHeaders: String = "", body: String = "") : Closeable {
        private val socket = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val url = "http://127.0.0.1:${socket.localPort}/"
        val received = CompletableFuture<List<String>>()
        private val thread = Thread {
            try {
                socket.accept().use { client ->
                    client.soTimeout = 5000
                    val reader = client.getInputStream().bufferedReader()
                    val headers = generateSequence { reader.readLine() }.takeWhile { it.isNotEmpty() }.toList()
                    val length = headers.firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }
                        ?.substringAfter(':')?.trim()?.toInt() ?: 0
                    repeat(length) { reader.read() }
                    received.complete(headers)
                    client.getOutputStream().write(("HTTP/1.1 $code Audit\r\n" + extraHeaders +
                        "Content-Length: ${body.toByteArray().size}\r\nConnection: close\r\n\r\n$body").toByteArray())
                }
            } catch (error: Exception) { if (!socket.isClosed) received.completeExceptionally(error) }
        }.apply { isDaemon = true; start() }
        override fun close() { socket.close(); thread.join(1000) }
    }
}
