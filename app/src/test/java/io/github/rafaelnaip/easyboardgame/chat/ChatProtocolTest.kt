package io.github.rafaelnaip.easyboardgame.chat

import io.github.rafaelnaip.easyboardgame.chat.ChatMessage.Role
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatProtocolTest {
    private fun json(s: String): JsonElement = Json.parseToJsonElement(s)

    @Test
    fun `corpo do pedido tem o formato do useChat do site`() {
        val body = chatRequestJson(
            gameId = "exemplo",
            locale = "pt-BR",
            sessionId = "0f8fad5b-d9cb-469f-a165-70867728950e",
            messages = listOf(
                ChatMessage("m1", Role.User, "Posso comprar duas cartas?"),
                ChatMessage("m2", Role.Assistant, "Não. (Fonte: p. 3)"),
                ChatMessage("m3", Role.User, "E com \"aspas\"?"),
            ),
        )
        assertEquals(
            json(
                """{"gameId":"exemplo","locale":"pt-BR","sessionId":"0f8fad5b-d9cb-469f-a165-70867728950e",
                "messages":[
                  {"id":"m1","role":"user","parts":[{"type":"text","text":"Posso comprar duas cartas?"}]},
                  {"id":"m2","role":"assistant","parts":[{"type":"text","text":"Não. (Fonte: p. 3)"}]},
                  {"id":"m3","role":"user","parts":[{"type":"text","text":"E com \"aspas\"?"}]}]}""",
            ),
            json(body),
        )
    }

    @Test
    fun `modelo escolhido vai no corpo`() {
        val body = chatRequestJson("exemplo", "en", "0f8fad5b-d9cb-469f-a165-70867728950e", emptyList(), model = "claude-haiku-5-5")
        assertEquals(
            json("""{"gameId":"exemplo","locale":"en","sessionId":"0f8fad5b-d9cb-469f-a165-70867728950e","messages":[],"model":"claude-haiku-5-5"}"""),
            json(body),
        )
    }

    @Test
    fun `pedaço de texto vira TextDelta`() {
        assertEquals(
            StreamEvent.TextDelta("Não. "),
            parseStreamLine("""data: {"type":"text-delta","id":"t1","delta":"Não. "}"""),
        )
    }

    @Test
    fun `erro no meio do stream traz a mensagem amigável`() {
        assertEquals(
            StreamEvent.Failure("Mensagem amigável"),
            parseStreamLine("""data: {"type":"error","errorText":"Mensagem amigável"}"""),
        )
    }

    @Test
    fun `fim do stream vira Finished`() {
        assertEquals(StreamEvent.Finished, parseStreamLine("data: [DONE]"))
        assertEquals(
            StreamEvent.Finished,
            parseStreamLine("""data: {"type":"finish","finishReason":"stop","messageMetadata":{"model":"m"}}"""),
        )
    }

    @Test
    fun `linhas que o app não usa são ignoradas`() {
        val ignored = listOf(
            "",
            """data: {"type":"start"}""",
            """data: {"type":"start-step"}""",
            """data: {"type":"text-start","id":"t1"}""",
            """data: {"type":"reasoning-delta","id":"r1","delta":"pensando"}""",
            """data: {"type":"finish-step"}""",
            ": comentário SSE",
            "data: {quebrado",
            // Not an SSE data line, even if it looks like a part.
            """{"type":"text-delta","id":"t1","delta":"solto"}""",
        )
        assertEquals(ignored.map { null }, ignored.map(::parseStreamLine))
    }

    @Test
    fun `erro em JSON traz o campo error`() {
        assertEquals(
            "Cole a sua chave para conversar.",
            errorMessageOf("""{"code":"missing_key","error":"Cole a sua chave para conversar."}"""),
        )
    }

    @Test
    fun `erro sem campo error ou fora de JSON dá null`() {
        assertNull(errorMessageOf("""{"code":"x"}"""))
        assertNull(errorMessageOf("<html>502</html>"))
        assertNull(errorMessageOf("""{"error":{"issues":[]}}"""))
        assertNull(errorMessageOf("""{"error":401}"""))
    }
}
