package io.github.rafaelnaip.easyboardgame.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.rafaelnaip.easyboardgame.chat.ChatError
import io.github.rafaelnaip.easyboardgame.chat.ChatMessage
import io.github.rafaelnaip.easyboardgame.chat.ChatMessage.Role
import io.github.rafaelnaip.easyboardgame.chat.ChatUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class ChatScreenTest {
    @get:Rule val compose = createComposeRule()
    private val asked = mutableListOf<String>()
    private var keyOpened = 0
    private var backs = 0

    private fun show(state: ChatUiState) = compose.setContent {
        ChatScreen("6: Siege", state, onAsk = { asked += it }, onOpenKey = { keyOpened++ }, onBack = { backs++ })
    }

    @Test
    fun `conversa vazia convida e as sugestões enviam a pergunta`() {
        show(ChatUiState())
        compose.onNodeWithText("Pergunte qualquer regra de 6: Siege").assertIsDisplayed()
        compose.onNodeWithText("Como se vence?").performClick()
        compose.onNodeWithText("Me ensina a jogar do zero").assertIsDisplayed()
        compose.onNodeWithText("Como funciona um turno?").assertIsDisplayed()
        assertEquals(listOf("Como se vence?"), asked)
    }

    @Test
    fun `resposta em Markdown mostra o texto e o selo da fonte, sem o parêntese cru`() {
        show(
            ChatUiState(
                messages = listOf(
                    ChatMessage("m1", Role.User, "Posso comprar duas?"),
                    ChatMessage("m2", Role.Assistant, "**Não.** Só uma por turno. (Fonte: 3. Turno, 3.1 Comprar, p. 3)"),
                ),
            ),
        )
        compose.onNodeWithText("Posso comprar duas?").assertIsDisplayed()
        compose.onNodeWithText("Não.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("§3.1 · p. 3", substring = true).assertIsDisplayed()
        compose.onNodeWithText("(Fonte:", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Pergunte qualquer regra", substring = true).assertDoesNotExist()
    }

    @Test
    fun `digitar e enviar manda a pergunta e limpa o campo`() {
        show(ChatUiState())
        compose.onNodeWithText("Sua pergunta").performTextInput("Quantas ações por turno?")
        compose.onNodeWithContentDescription("Enviar").performClick()
        assertEquals(listOf("Quantas ações por turno?"), asked)
        compose.onNodeWithText("Quantas ações por turno?").assertDoesNotExist()
    }

    @Test
    fun `campo vazio não envia`() {
        show(ChatUiState())
        compose.onNodeWithContentDescription("Enviar").assertIsNotEnabled()
    }

    @Test
    fun `enquanto responde mostra que está consultando e não deixa enviar`() {
        show(
            ChatUiState(
                messages = listOf(ChatMessage("m1", Role.User, "P"), ChatMessage("m2", Role.Assistant, "")),
                sending = true,
            ),
        )
        compose.onNodeWithText("Consultando o manual…").assertIsDisplayed()
        compose.onNodeWithText("Sua pergunta").performTextInput("outra")
        compose.onNodeWithContentDescription("Enviar").assertIsNotEnabled()
    }

    @Test
    fun `sem chave explica e leva para a tela da chave`() {
        show(ChatUiState(error = ChatError.NeedsKey))
        compose.onNodeWithText("Para conversar, cole a sua chave da Anthropic.").assertIsDisplayed()
        compose.onNodeWithText("Colocar chave").performClick()
        assertEquals(1, keyOpened)
    }

    @Test
    fun `erro do servidor mostra a mensagem dele`() {
        show(ChatUiState(error = ChatError.Server("Sua chave da Anthropic não foi aceita.")))
        compose.onNodeWithText("Não consegui responder").assertIsDisplayed()
        compose.onNodeWithText("Sua chave da Anthropic não foi aceita.").assertIsDisplayed()
    }

    @Test
    fun `falha de rede e erro HTTP têm mensagens próprias`() {
        show(ChatUiState(error = ChatError.Network))
        compose.onNodeWithText("A conexão caiu antes da resposta terminar. Tente de novo.").assertIsDisplayed()
    }

    @Test
    fun `erro HTTP sem mensagem mostra o código`() {
        show(ChatUiState(error = ChatError.Http(502)))
        compose.onNodeWithText("O servidor respondeu com erro 502. Tente de novo em instantes.").assertIsDisplayed()
    }

    @Test
    fun `voltar e abrir a chave pelo cabeçalho`() {
        show(ChatUiState())
        compose.onNodeWithContentDescription("Voltar ao catálogo").performClick()
        compose.onNodeWithContentDescription("Chave").performClick()
        assertEquals(1, backs)
        assertEquals(1, keyOpened)
    }

    @Test
    @Config(qualifiers = "en")
    fun `em inglês`() {
        show(ChatUiState())
        compose.onNodeWithText("Ask about any rule of 6: Siege").assertIsDisplayed()
        compose.onNodeWithText("How do you win?").assertIsDisplayed()
    }
}
