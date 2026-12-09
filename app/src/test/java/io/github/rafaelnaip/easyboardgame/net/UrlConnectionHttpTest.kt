package io.github.rafaelnaip.easyboardgame.net

import com.sun.net.httpserver.HttpServer
import io.github.rafaelnaip.easyboardgame.catalog.HttpResponse
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket

class UrlConnectionHttpTest {
    private lateinit var server: HttpServer
    private val base get() = "http://127.0.0.1:${server.address.port}"

    @Before
    fun start() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/ok") { ex ->
            val body = """{"games":[],"nome":"ação"}""".toByteArray(Charsets.UTF_8)
            ex.responseHeaders.add("content-type", "application/json; charset=utf-8")
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.createContext("/falha") { ex ->
            val body = "erro".toByteArray()
            ex.sendResponseHeaders(500, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.start()
    }

    @After
    fun stop() = server.stop(0)

    @Test
    fun `devolve status e corpo em UTF-8`() = runTest {
        assertEquals(HttpResponse(200, """{"games":[],"nome":"ação"}"""), UrlConnectionHttp().get("$base/ok"))
    }

    @Test
    fun `erro do servidor devolve o status sem lançar exceção`() = runTest {
        assertEquals(HttpResponse(500, "erro"), UrlConnectionHttp().get("$base/falha"))
    }

    @Test
    fun `servidor fora do ar lança IOException`() {
        val freePort = ServerSocket(0).use { it.localPort }
        assertThrows(IOException::class.java) {
            kotlinx.coroutines.runBlocking { UrlConnectionHttp().get("http://127.0.0.1:$freePort/ok") }
        }
    }
}
