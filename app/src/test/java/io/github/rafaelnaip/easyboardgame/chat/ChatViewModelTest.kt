package io.github.rafaelnaip.easyboardgame.chat

import io.github.rafaelnaip.easyboardgame.chat.ChatMessage.Role
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val sent = mutableListOf<ChatRequest>()
    private var ids = 0

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun vm(key: String? = "sk-teste", model: String? = null, answer: (ChatRequest) -> Flow<StreamEvent>) =
        ChatViewModel(
            gameId = "exemplo",
            locale = "pt-BR",
            sessionId = "sessao-0000-0000-0000",
            apiKey = { key },
            send = { r -> sent += r; answer(r) },
            newId = { "m${++ids}" },
            model = { model },
        )

    @Test
    fun `pergunta e resposta em partes viram duas mensagens`() = runTest(dispatcher) {
        val vm = vm { flowOf(StreamEvent.TextDelta("Não. "), StreamEvent.TextDelta("(Fonte: p. 3)"), StreamEvent.Finished) }
        vm.ask("  Posso comprar duas?  ")
        advanceUntilIdle()
        assertEquals(
            ChatUiState(
                messages = listOf(
                    ChatMessage("m1", Role.User, "Posso comprar duas?"),
                    ChatMessage("m2", Role.Assistant, "Não. (Fonte: p. 3)"),
                ),
            ),
            vm.state.value,
        )
    }

    @Test
    fun `manda o jogo, o idioma, a sessão, a chave e só a conversa até a pergunta`() = runTest(dispatcher) {
        val vm = vm(model = "claude-haiku-5-5") { flowOf(StreamEvent.TextDelta("R1"), StreamEvent.Finished) }
        vm.ask("P1")
        advanceUntilIdle()
        vm.ask("P2")
        advanceUntilIdle()
        assertEquals(
            ChatRequest(
                gameId = "exemplo",
                locale = "pt-BR",
                sessionId = "sessao-0000-0000-0000",
                messages = listOf(
                    ChatMessage("m1", Role.User, "P1"),
                    ChatMessage("m2", Role.Assistant, "R1"),
                    ChatMessage("m3", Role.User, "P2"),
                ),
                apiKey = "sk-teste",
                model = "claude-haiku-5-5",
            ),
            sent.last(),
        )
    }

    @Test
    fun `enquanto a resposta chega fica enviando e o texto cresce`() = runTest(dispatcher) {
        val channel = Channel<StreamEvent>(Channel.UNLIMITED)
        val vm = vm { channel.consumeAsFlow() }
        vm.ask("P")
        channel.send(StreamEvent.TextDelta("Me"))
        advanceUntilIdle()
        assertEquals(true, vm.state.value.sending)
        assertEquals("Me", vm.state.value.messages.last().text)
        channel.send(StreamEvent.TextDelta("io"))
        channel.send(StreamEvent.Finished)
        advanceUntilIdle()
        assertEquals(false, vm.state.value.sending)
        assertEquals("Meio", vm.state.value.messages.last().text)
    }

    @Test
    fun `pergunta em branco não envia`() = runTest(dispatcher) {
        val vm = vm { flowOf(StreamEvent.Finished) }
        vm.ask("   ")
        advanceUntilIdle()
        assertEquals(ChatUiState(), vm.state.value)
        assertEquals(0, sent.size)
    }

    @Test
    fun `sem chave pede a chave e não envia`() = runTest(dispatcher) {
        val vm = vm(key = null) { flowOf(StreamEvent.Finished) }
        vm.ask("P")
        advanceUntilIdle()
        assertEquals(ChatUiState(error = ChatError.NeedsKey), vm.state.value)
        assertEquals(0, sent.size)
    }

    @Test
    fun `não manda outra pergunta enquanto responde`() = runTest(dispatcher) {
        val channel = Channel<StreamEvent>(Channel.UNLIMITED)
        val vm = vm { channel.consumeAsFlow() }
        vm.ask("P1")
        advanceUntilIdle()
        vm.ask("P2")
        advanceUntilIdle()
        assertEquals(1, sent.size)
        assertEquals(listOf("P1", ""), vm.state.value.messages.map { it.text })
    }

    @Test
    fun `erro do servidor sem texto tira a resposta vazia e mostra a mensagem`() = runTest(dispatcher) {
        val vm = vm { flowOf(StreamEvent.Failure("Sua chave não vale.")) }
        vm.ask("P")
        advanceUntilIdle()
        assertEquals(
            ChatUiState(messages = listOf(ChatMessage("m1", Role.User, "P")), error = ChatError.Server("Sua chave não vale.")),
            vm.state.value,
        )
    }

    @Test
    fun `corte no meio guarda o que chegou e avisa falha de rede`() = runTest(dispatcher) {
        val vm = vm { flowOf(StreamEvent.TextDelta("Parte"), StreamEvent.NetworkError) }
        vm.ask("P")
        advanceUntilIdle()
        assertEquals(
            ChatUiState(
                messages = listOf(ChatMessage("m1", Role.User, "P"), ChatMessage("m2", Role.Assistant, "Parte")),
                error = ChatError.Network,
            ),
            vm.state.value,
        )
    }

    @Test
    fun `erro HTTP sem mensagem guarda o status`() = runTest(dispatcher) {
        val vm = vm { flowOf(StreamEvent.HttpError(502)) }
        vm.ask("P")
        advanceUntilIdle()
        assertEquals(ChatError.Http(502), vm.state.value.error)
    }

    @Test
    fun `nova pergunta limpa o erro anterior`() = runTest(dispatcher) {
        var first = true
        val vm = vm { if (first) { first = false; flowOf(StreamEvent.NetworkError) } else flowOf(StreamEvent.TextDelta("ok"), StreamEvent.Finished) }
        vm.ask("P1")
        advanceUntilIdle()
        assertEquals(ChatError.Network, vm.state.value.error)
        vm.ask("P2")
        // Cleared as soon as the new question goes, not only when its answer ends.
        assertEquals(null, vm.state.value.error)
        advanceUntilIdle()
        assertEquals(null, vm.state.value.error)
        assertEquals("ok", vm.state.value.messages.last().text)
    }
}
