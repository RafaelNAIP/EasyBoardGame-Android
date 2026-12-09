package io.github.rafaelnaip.easyboardgame.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.rafaelnaip.easyboardgame.AppDeps
import io.github.rafaelnaip.easyboardgame.KeyAccess
import io.github.rafaelnaip.easyboardgame.catalog.CatalogState
import io.github.rafaelnaip.easyboardgame.catalog.Game
import io.github.rafaelnaip.easyboardgame.chat.ChatRequest
import io.github.rafaelnaip.easyboardgame.chat.StreamEvent
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class AppTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private class MemoryKeys(var key: String? = null) : KeyAccess {
        override fun load() = key
        override fun save(key: String) { this.key = key }
        override fun clear() { key = null }
    }

    private val siege = Game("rainbow-six-siege", "6: Siege", "1", "pt-BR")
    private val sent = mutableListOf<ChatRequest>()

    private fun start(keys: MemoryKeys) = compose.setContent {
        EasyBoardGameApp(
            AppDeps(
                loadCatalog = { CatalogState.Loaded(listOf(siege)) },
                sendChat = { sent += it; flowOf(StreamEvent.TextDelta("Não. (Fonte: p. 3)"), StreamEvent.Finished) },
                keys = keys,
                locale = "pt-BR",
            ),
        )
    }

    @Test
    fun `do catálogo para o chat do jogo e de volta`() {
        start(MemoryKeys("sk-ant-chave"))
        compose.onNodeWithText("6: Siege").performClick()
        compose.onNodeWithText("Pergunte qualquer regra de 6: Siege").assertIsDisplayed()
        compose.onNodeWithContentDescription("Voltar ao catálogo").performClick()
        compose.onNodeWithText("Pergunte qualquer regra", substring = true).assertDoesNotExist()
        compose.onNodeWithText("6: Siege").assertIsDisplayed()
    }

    @Test
    fun `pergunta usa a chave salva e o jogo escolhido`() {
        start(MemoryKeys("sk-ant-chave"))
        compose.onNodeWithText("6: Siege").performClick()
        compose.onNodeWithText("Como se vence?").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("p. 3", substring = true).assertIsDisplayed()
        assertEquals(listOf("rainbow-six-siege" to "sk-ant-chave"), sent.map { it.gameId to it.apiKey })
        assertEquals("pt-BR", sent.single().locale)
    }

    @Test
    fun `sem chave o chat leva à tela da chave e a chave salva volta a valer`() {
        val keys = MemoryKeys()
        start(keys)
        compose.onNodeWithText("6: Siege").performClick()
        compose.onNodeWithText("Como se vence?").performClick()
        compose.onNodeWithText("Colocar chave").performClick()
        compose.onNodeWithText("Sua chave da Anthropic").performTextInput("  sk-ant-nova  ")
        compose.onNodeWithText("Salvar chave").performClick()
        assertEquals("sk-ant-nova", keys.key)
        compose.onNodeWithText("Chave salva: …nova").assertIsDisplayed()
        compose.onNodeWithContentDescription("Voltar ao catálogo").performClick()
        compose.onNodeWithText("Como se vence?").assertDoesNotExist()
        compose.onNodeWithText("Sua pergunta").performTextInput("Como se vence?")
        compose.onNodeWithContentDescription("Enviar").performClick()
        compose.waitForIdle()
        assertEquals(listOf("sk-ant-nova"), sent.map { it.apiKey })
    }

    @Test
    fun `chave em formato errado não é salva`() {
        val keys = MemoryKeys()
        start(keys)
        compose.onNodeWithText("6: Siege").performClick()
        compose.onNodeWithContentDescription("Chave").performClick()
        compose.onNodeWithText("Sua chave da Anthropic").performTextInput("sk ant")
        compose.onNodeWithText("Salvar chave").performClick()
        assertEquals(null, keys.key)
        compose.onNodeWithText("Essa chave não parece certa", substring = true).assertIsDisplayed()
    }

    @Test
    fun `esquecer a chave apaga do aparelho`() {
        val keys = MemoryKeys("sk-ant-velha")
        start(keys)
        compose.onNodeWithText("6: Siege").performClick()
        compose.onNodeWithContentDescription("Chave").performClick()
        compose.onNodeWithText("Esquecer chave").performClick()
        assertEquals(null, keys.key)
        compose.onNodeWithText("Chave salva", substring = true).assertDoesNotExist()
    }

    @Test
    fun `botão voltar do sistema volta da chave para o chat e do chat para o catálogo`() {
        start(MemoryKeys("sk-ant-chave"))
        compose.onNodeWithText("6: Siege").performClick()
        compose.onNodeWithContentDescription("Chave").performClick()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Pergunte qualquer regra de 6: Siege").assertIsDisplayed()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("6: Siege").assertIsDisplayed()
        compose.onNodeWithText("Pergunte qualquer regra", substring = true).assertDoesNotExist()
    }
}
