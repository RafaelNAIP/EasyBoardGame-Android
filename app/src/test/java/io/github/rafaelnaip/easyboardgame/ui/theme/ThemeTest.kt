package io.github.rafaelnaip.easyboardgame.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    private fun hex(c: Color) = "#%06x".format(c.toArgb() and 0xFFFFFF)

    @Test
    fun `tokens têm os mesmos valores do site`() {
        val t = EbgTokens
        assertEquals(
            listOf(
                "#181d27", "#f1f4e8", "#254d32", "#69b578", "#181d27", "#3a7d44", "#ffffff",
                "#1f2633", "#b3bfa3", "#d0db97", "#181d27", "#f87171", "#181d27", "#3a7d44",
            ),
            listOf(
                t.background, t.foreground, t.card, t.primary, t.primaryForeground, t.secondary,
                t.secondaryForeground, t.muted, t.mutedForeground, t.accent, t.accentForeground,
                t.destructive, t.destructiveForeground, t.border,
            ).map(::hex),
        )
    }

    @Test
    fun `contraste segue a fórmula do WCAG`() {
        assertEquals(21.0, contrastRatio(Color.White, Color.Black), 0.01)
        assertEquals(21.0, contrastRatio(Color.Black, Color.White), 0.01)
        assertEquals(1.0, contrastRatio(EbgTokens.card, EbgTokens.card), 0.001)
        // Values measured in docs/DESIGN.md of the site.
        assertEquals(11.47, contrastRatio(EbgTokens.accent, EbgTokens.background), 0.01)
        assertEquals(5.00, contrastRatio(Color.White, EbgTokens.secondary), 0.01)
        assertEquals(3.88, contrastRatio(EbgTokens.primary, EbgTokens.card), 0.01)
    }

    @Test
    fun `papéis do Material vêm dos tokens`() {
        val s = ebgColorScheme()
        assertEquals(
            listOf(
                EbgTokens.background, EbgTokens.foreground, EbgTokens.background, EbgTokens.foreground,
                EbgTokens.card, EbgTokens.primary, EbgTokens.primaryForeground, EbgTokens.secondary,
                EbgTokens.secondaryForeground, EbgTokens.accent, EbgTokens.accentForeground,
                EbgTokens.destructive, EbgTokens.destructiveForeground, EbgTokens.muted,
                EbgTokens.mutedForeground, EbgTokens.border,
            ),
            listOf(
                s.background, s.onBackground, s.surface, s.onSurface, s.surfaceContainerHighest,
                s.primary, s.onPrimary, s.secondary, s.onSecondary, s.tertiary, s.onTertiary,
                s.error, s.onError, s.surfaceVariant, s.onSurfaceVariant, s.outline,
            ),
        )
    }

    @Test
    fun `todo par de texto do tema passa no AA`() {
        val s = ebgColorScheme()
        val pairs = mapOf(
            "texto sobre o fundo" to (s.onBackground to s.background),
            "texto sobre a superfície" to (s.onSurface to s.surface),
            "texto sobre o card" to (s.onSurface to s.surfaceContainerHighest),
            "texto do botão principal" to (s.onPrimary to s.primary),
            "texto sobre o secundário" to (s.onSecondary to s.secondary),
            "texto sobre o destaque" to (s.onTertiary to s.tertiary),
            "texto sobre o erro" to (s.onError to s.error),
            "erro sobre o fundo" to (s.error to s.background),
            "secundário sobre o fundo" to (s.onSurfaceVariant to s.background),
            "secundário sobre o card" to (s.onSurfaceVariant to s.surfaceContainerHighest),
            "primário sobre o fundo" to (s.primary to s.background),
        )
        val failing = pairs.filterValues { (fg, bg) -> contrastRatio(fg, bg) < 4.5 }.keys
        assertTrue("pares abaixo de 4,5: $failing", failing.isEmpty())
    }
}
