package io.github.rafaelnaip.easyboardgame.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * The site's semantic tokens (docs/DESIGN.md and app/globals.css of EasyBoardGame), same values.
 * Screens use MaterialTheme roles filled from these, never a palette name or a literal color.
 */
object EbgTokens {
    val background = Color(0xFF181D27) // shadow-grey
    val foreground = Color(0xFFF1F4E8)
    val card = Color(0xFF254D32) // dark-spruce
    val primary = Color(0xFF69B578) // emerald
    val primaryForeground = Color(0xFF181D27)
    val secondary = Color(0xFF3A7D44) // fern
    val secondaryForeground = Color(0xFFFFFFFF)
    val muted = Color(0xFF1F2633)
    val mutedForeground = Color(0xFFB3BFA3)
    val accent = Color(0xFFD0DB97) // vanilla-custard
    val accentForeground = Color(0xFF181D27)
    val destructive = Color(0xFFF87171)
    val destructiveForeground = Color(0xFF181D27)
    val border = Color(0xFF3A7D44) // fern: borders only, never text
}

/** WCAG 2 relative luminance of an sRGB channel in 0..1. */
private fun channel(c: Float): Double {
    val v = c.toDouble()
    return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
}

private fun luminance(c: Color): Double =
    0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

/** WCAG contrast ratio between two opaque colors, from 1 to 21. */
fun contrastRatio(a: Color, b: Color): Double {
    val la = luminance(a)
    val lb = luminance(b)
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
}

/** Material 3 dark scheme filled from the site tokens. Dark only, like the site. */
fun ebgColorScheme(): ColorScheme = darkColorScheme(
    background = EbgTokens.background,
    onBackground = EbgTokens.foreground,
    surface = EbgTokens.background,
    onSurface = EbgTokens.foreground,
    // Filled cards (catalog, assistant bubble) sit on this role.
    surfaceContainerHighest = EbgTokens.card,
    primary = EbgTokens.primary,
    onPrimary = EbgTokens.primaryForeground,
    secondary = EbgTokens.secondary,
    onSecondary = EbgTokens.secondaryForeground,
    tertiary = EbgTokens.accent,
    onTertiary = EbgTokens.accentForeground,
    error = EbgTokens.destructive,
    onError = EbgTokens.destructiveForeground,
    surfaceVariant = EbgTokens.muted,
    onSurfaceVariant = EbgTokens.mutedForeground,
    outline = EbgTokens.border,
)

@Composable
fun EbgTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ebgColorScheme(), content = content)
}
