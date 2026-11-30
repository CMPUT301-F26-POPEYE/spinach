package com.example.spinach.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "build the accessibility menu (#95)"

/**
 * US 01.15.01: the high contrast colours for light mode. Text is at least 7:1 against its
 * background (WCAG AAA).
 */
internal val HighContrastLight: ColorScheme = highContrast(
    base = lightColorScheme(),
    background = Color.White,
    container = Color(0xFFE8E8E8),
    content = Color.Black,
    accent = Color(0xFF00306E),
    accentContainer = Color(0xFFD6E4FF),
    error = Color(0xFF8C0009),
    errorContainer = Color(0xFFFFE5E2),
)

/**
 * US 01.15.01: the high contrast colours for dark mode. Text is at least 7:1 against its
 * background (WCAG AAA).
 */
internal val HighContrastDark: ColorScheme = highContrast(
    base = darkColorScheme(),
    background = Color.Black,
    container = Color(0xFF242424),
    content = Color.White,
    accent = Color(0xFFFFE04A),
    accentContainer = Color(0xFF3D3500),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF4A0004),
)

/**
 * Builds a high contrast colour scheme. Every role is set, because Material fills in its own
 * softer colours for the ones left out.
 */
private fun highContrast(
    base: ColorScheme,
    background: Color,
    container: Color,
    content: Color,
    accent: Color,
    accentContainer: Color,
    error: Color,
    errorContainer: Color,
): ColorScheme = base.copy(
    primary = accent,
    onPrimary = background,
    primaryContainer = accentContainer,
    onPrimaryContainer = content,
    inversePrimary = background,
    secondary = accent,
    onSecondary = background,
    secondaryContainer = accentContainer,
    onSecondaryContainer = content,
    tertiary = accent,
    onTertiary = background,
    tertiaryFixedDim = accent,
    tertiaryContainer = accentContainer,
    onTertiaryContainer = content,
    background = background,
    onBackground = content,
    surface = background,
    onSurface = content,
    surfaceVariant = container,
    onSurfaceVariant = content,
    surfaceTint = accent,
    inverseSurface = content,
    inverseOnSurface = background,
    error = error,
    onError = background,
    errorContainer = errorContainer,
    onErrorContainer = content,
    outline = content,
    outlineVariant = content,
    surfaceBright = background,
    surfaceDim = container,
    surfaceContainer = container,
    surfaceContainerHigh = container,
    surfaceContainerHighest = container,
    surfaceContainerLow = background,
    surfaceContainerLowest = background,
)

/**
 * US 01.15.01: scales the theme's text styles. Changing LocalDensity instead would miss
 * dialogs, because each dialog window sets its own density.
 */
internal fun Typography.scaledBy(scale: Float): Typography {
    fun TextStyle.scaled() = copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)
    return copy(
        displayLarge = displayLarge.scaled(),
        displayMedium = displayMedium.scaled(),
        displaySmall = displaySmall.scaled(),
        headlineLarge = headlineLarge.scaled(),
        headlineMedium = headlineMedium.scaled(),
        headlineSmall = headlineSmall.scaled(),
        titleLarge = titleLarge.scaled(),
        titleMedium = titleMedium.scaled(),
        titleSmall = titleSmall.scaled(),
        bodyLarge = bodyLarge.scaled(),
        bodyMedium = bodyMedium.scaled(),
        bodySmall = bodySmall.scaled(),
        labelLarge = labelLarge.scaled(),
        labelMedium = labelMedium.scaled(),
        labelSmall = labelSmall.scaled(),
    )
}
