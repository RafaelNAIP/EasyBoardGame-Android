package io.github.rafaelnaip.easyboardgame

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppDepsTest {
    @Test
    fun `idioma do aparelho vira um dos dois do servidor`() {
        val cases = listOf(
            Locale.forLanguageTag("pt-BR") to "pt-BR",
            Locale.forLanguageTag("pt-PT") to "pt-BR",
            Locale.forLanguageTag("en-US") to "en",
            Locale.forLanguageTag("en-GB") to "en",
            Locale.forLanguageTag("es-ES") to "pt-BR",
        )
        assertEquals(cases.map { it.second }, cases.map { serverLocale(it.first) })
    }
}
