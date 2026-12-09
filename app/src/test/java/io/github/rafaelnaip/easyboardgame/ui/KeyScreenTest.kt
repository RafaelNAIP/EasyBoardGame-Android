package io.github.rafaelnaip.easyboardgame.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class KeyScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `máscara mostra só o fim da chave`() {
        assertEquals("…WXYZ", maskKey("sk-ant-api03-abcdefWXYZ"))
        assertEquals("…", maskKey("abc"))
        assertEquals("…abcd", maskKey("abcd"))
    }

    @Test
    fun `sem chave salva pede a chave e salva o que foi colado`() {
        val saved = mutableListOf<String>()
        compose.setContent { KeyScreen(null, onSave = { saved += it; true }, onForget = {}, onBack = {}) }
        compose.onNodeWithText("A chave fica salva só neste aparelho", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Sua chave da Anthropic").performTextInput("sk-ant-123")
        compose.onNodeWithText("Salvar chave").performClick()
        assertEquals(listOf("sk-ant-123"), saved)
    }

    @Test
    fun `chave em formato inválido avisa`() {
        compose.setContent { KeyScreen(null, onSave = { false }, onForget = {}, onBack = {}) }
        compose.onNodeWithText("Sua chave da Anthropic").performTextInput("sk ant")
        compose.onNodeWithText("Salvar chave").performClick()
        compose.onNodeWithText("Essa chave não parece certa. Cole a chave inteira, sem espaços.").assertIsDisplayed()
    }

    @Test
    fun `chave salva aparece mascarada e pode ser esquecida`() {
        var forgot = 0
        compose.setContent { KeyScreen("sk-ant-api03-abcdefWXYZ", onSave = { true }, onForget = { forgot++ }, onBack = {}) }
        compose.onNodeWithText("Chave salva: …WXYZ").assertIsDisplayed()
        compose.onNodeWithText("abcdef", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Esquecer chave").performClick()
        assertEquals(1, forgot)
    }
}
