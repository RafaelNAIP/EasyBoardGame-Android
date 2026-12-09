package io.github.rafaelnaip.easyboardgame.chat

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import io.github.rafaelnaip.easyboardgame.chat.ChatMessage.Role
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.InetSocketAddress
import java.net.ServerSocket

class ChatClientTest {
    private var server: HttpServer? = null
    private var seen: Triple<String, Map<String, String>, String>? = null

    private fun serve(status: Int, body: String, contentType: String = "text/event-stream") {
        val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        s.createContext("/") { ex: HttpExchange ->
            seen = Triple(
                "${ex.requestMethod} ${ex.requestURI.path}",
                mapOf(
                    "x-llm-key" to ex.requestHeaders.getFirst("x-llm-key").orEmpty(),
                    "content-type" to ex.requestHeaders.getFirst("content-type").orEmpty(),
                ),
                ex.requestBody.readBytes().toString(Charsets.UTF_8),
            )
            val bytes = body.toByteArray(Charsets.UTF_8)
            ex.responseHeaders.add("content-type", contentType)
            ex.sendResponseHeaders(status, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        s.start()
        server = s
    }

    @After fun stop() { server?.stop(0) }

    private val base get() = "http://127.0.0.1:${server!!.address.port}/"
    private val request = ChatRequest(
        gameId = "exemplo",
        locale = "pt-BR",
        sessionId = "0f8fad5b-d9cb-469f-a165-70867728950e",
        messages = listOf(ChatMessage("m1", Role.User, "Posso?")),
        apiKey = "sk-ant-teste",
    )

    private fun events() = runBlocking { ChatClient(base).send(request).toList() }

    private val okStream = listOf(
        """data: {"type":"start"}""",
        """data: {"type":"text-delta","id":"t1","delta":"Não. "}""",
        """data: {"type":"text-delta","id":"t1","delta":"(Fonte: p. 3)"}""",
        """data: {"type":"finish","finishReason":"stop"}""",
        "data: [DONE]",
    ).joinToString("\n\n", postfix = "\n\n")

    @Test
    fun `manda POST em api chat com a chave no cabeçalho e o corpo do useChat`() {
        serve(200, okStream)
        events()
        val (line, headers, body) = seen!!
        assertEquals("POST /api/chat", line)
        assertEquals("sk-ant-teste", headers["x-llm-key"])
        assertEquals("application/json; charset=utf-8", headers["content-type"])
        assertEquals(chatRequestJson("exemplo", "pt-BR", request.sessionId, request.messages), body)
        // The key never goes in the body.
        assertEquals(false, body.contains("sk-ant-teste"))
    }

    @Test
    fun `resposta em partes vira os eventos na ordem e para no fim`() {
        serve(200, okStream)
        assertEquals(
            listOf(StreamEvent.TextDelta("Não. "), StreamEvent.TextDelta("(Fonte: p. 3)"), StreamEvent.Finished),
            events(),
        )
    }

    @Test
    fun `erro no meio do stream chega como Failure e encerra`() {
        serve(200, "data: {\"type\":\"start\"}\n\ndata: {\"type\":\"error\",\"errorText\":\"Sua chave não vale.\"}\n\ndata: [DONE]\n\n")
        assertEquals(listOf(StreamEvent.Failure("Sua chave não vale.")), events())
    }

    @Test
    fun `erro em JSON antes do stream traz a mensagem do servidor`() {
        serve(401, """{"code":"missing_key","error":"Cole a sua chave."}""", "application/json")
        assertEquals(listOf(StreamEvent.Failure("Cole a sua chave.")), events())
    }

    @Test
    fun `erro sem mensagem vira HttpError com o status`() {
        serve(502, "<html>Bad gateway</html>", "text/html")
        assertEquals(listOf(StreamEvent.HttpError(502)), events())
    }

    @Test
    fun `stream que acaba sem o fim é falha de rede`() {
        serve(200, "data: {\"type\":\"text-delta\",\"id\":\"t1\",\"delta\":\"Não\"}\n\n")
        assertEquals(listOf(StreamEvent.TextDelta("Não"), StreamEvent.NetworkError), events())
    }

    @Test
    fun `servidor fora do ar é falha de rede`() {
        val port = ServerSocket(0).use { it.localPort }
        val got = runBlocking { ChatClient("http://127.0.0.1:$port").send(request).toList() }
        assertEquals(listOf(StreamEvent.NetworkError), got)
    }
}
