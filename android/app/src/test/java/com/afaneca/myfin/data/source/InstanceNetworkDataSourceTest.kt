package com.afaneca.myfin.data.source

import com.afaneca.myfin.domain.common.Result
import com.squareup.moshi.Moshi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

class InstanceNetworkDataSourceTest {
    @Test fun publicProbeTargetsCandidateAndRequiresMyFinMetadata() = runBlocking {
        val server = ServerSocket(0).apply { soTimeout = 10000 }
        val requests = CopyOnWriteArrayList<String>()
        val replies = listOf(
            200 to """{"info":"MyFin API","version":"5.2.0"}""",
            200 to """{"info":"Other service","version":"1"}""",
            200 to "<html>Website</html>",
            503 to "{}",
        )
        val worker = thread(isDaemon = true) {
            replies.forEach { (code, body) ->
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    val lines = mutableListOf<String>()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        lines += line
                    }
                    requests += lines.joinToString("\n")
                    val bytes = body.toByteArray()
                    val headers = "HTTP/1.1 $code Response\r\nContent-Type: application/json\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
                    socket.getOutputStream().write(headers.toByteArray() + bytes)
                }
            }
        }
        try {
            val source = RetrofitInstanceNetworkDataSource(Moshi.Builder().build())
            val url = "http://127.0.0.1:${server.localPort}/"
            assertTrue(source.checkInstance(url) is Result.Success)
            repeat(3) { assertTrue(source.checkInstance(url) is Result.Error) }
            assertEquals(4, requests.size)
            requests.forEach {
                assertTrue(it.startsWith("GET / HTTP/1.1"))
                assertFalse(it.contains("authusername:", ignoreCase = true))
                assertFalse(it.contains("sessionkey:", ignoreCase = true))
            }
        } finally { server.close(); worker.join(1000) }
    }
}
