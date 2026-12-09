package io.github.rafaelnaip.easyboardgame.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.rafaelnaip.easyboardgame.catalog.CatalogFailure
import io.github.rafaelnaip.easyboardgame.catalog.CatalogState
import io.github.rafaelnaip.easyboardgame.catalog.Game
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
// Robolectric defaults to en-US; the app's default text is Portuguese.
@Config(sdk = [35], qualifiers = "pt-rBR")
class CatalogScreenTest {
    @get:Rule val compose = createComposeRule()

    private val siege = Game(
        id = "rainbow-six-siege", name = "6: Siege", manualVersion = "1", language = "pt-BR",
        description = "Atacantes contra Defensores.", minPlayers = 2, maxPlayers = 4, playTimeMinutes = 60,
    )

    @Test
    fun `carregando mostra o aviso`() {
        compose.setContent { CatalogScreen(CatalogState.Loading, onRetry = {}) }
        compose.onNodeWithText("Carregando os jogos…").assertIsDisplayed()
    }

    @Test
    fun `lista nome, descrição, jogadores e tempo de cada jogo`() {
        val other = Game("exemplo", "Exemplo", "1", "pt-BR", minPlayers = 3, maxPlayers = 3)
        compose.setContent { CatalogScreen(CatalogState.Loaded(listOf(siege, other)), onRetry = {}) }
        compose.onNodeWithText("6: Siege").assertIsDisplayed()
        compose.onNodeWithText("Atacantes contra Defensores.").assertIsDisplayed()
        compose.onNodeWithText("2 a 4 jogadores · 60 min").assertIsDisplayed()
        compose.onNodeWithText("Exemplo").assertIsDisplayed()
        compose.onNodeWithText("3 jogadores").assertIsDisplayed()
    }

    @Test
    fun `um jogador fica no singular`() {
        val solo = Game("solo", "Solo", "1", "pt-BR", minPlayers = 1, maxPlayers = 1, playTimeMinutes = 20)
        compose.setContent { CatalogScreen(CatalogState.Loaded(listOf(solo)), onRetry = {}) }
        compose.onNodeWithText("1 jogador · 20 min").assertIsDisplayed()
    }

    @Test
    fun `catálogo vazio avisa`() {
        compose.setContent { CatalogScreen(CatalogState.Loaded(emptyList()), onRetry = {}) }
        compose.onNodeWithText("Nenhum jogo no catálogo ainda.").assertIsDisplayed()
    }

    @Test
    fun `sem rede mostra o aviso e tentar de novo chama onRetry`() {
        var retries = 0
        compose.setContent { CatalogScreen(CatalogState.Failed(CatalogFailure.Network), onRetry = { retries++ }) }
        compose.onNodeWithText("Sem conexão. Confira a internet e tente de novo.").assertIsDisplayed()
        compose.onNodeWithText("Tentar de novo").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `falha do servidor tem aviso próprio`() {
        compose.setContent { CatalogScreen(CatalogState.Failed(CatalogFailure.Server), onRetry = {}) }
        compose.onNodeWithText("O servidor não respondeu agora. Tente de novo em instantes.").assertIsDisplayed()
    }

    @Test
    fun `resposta inesperada tem aviso próprio`() {
        compose.setContent { CatalogScreen(CatalogState.Failed(CatalogFailure.Format), onRetry = {}) }
        compose.onNodeWithText("O servidor respondeu algo inesperado. Atualize o app ou tente mais tarde.")
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "en")
    fun `em inglês usa os textos em inglês`() {
        compose.setContent { CatalogScreen(CatalogState.Loaded(listOf(siege)), onRetry = {}) }
        compose.onNodeWithText("2 to 4 players · 60 min").assertIsDisplayed()
    }
}
