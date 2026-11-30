package com.example.spinach.ui.theme

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.spinach.AccessibilitySettings

/** The colours for dark mode. */
private val DarkColorScheme = darkColorScheme(
    primary = MintBright,
    onPrimary = ForestDark,
    primaryContainer = Forest,
    onPrimaryContainer = Mint,
    secondary = MossLight,
    onSecondary = ForestDark,
    secondaryContainer = Moss,
    onSecondaryContainer = Color.White,
    tertiary = AmberBright,
    onTertiary = Ink,
    tertiaryFixedDim = AmberBright,
    tertiaryContainer = Amber,
    onTertiaryContainer = Color.White,
    background = Night,
    onBackground = Cream,
    surface = Night,
    onSurface = Cream,
    surfaceVariant = NightHigh,
    onSurfaceVariant = MossLight,
    outline = Color(0xFF8B9589),
    outlineVariant = Color(0xFF3C463D),
    surfaceContainerLowest = Night,
    surfaceContainerLow = NightCard,
    surfaceContainer = NightCard,
    surfaceContainerHigh = NightHigh,
    surfaceContainerHighest = NightHigh,
)

/** The colours for light mode. */
private val LightColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = Mint,
    onPrimaryContainer = ForestDark,
    secondary = Moss,
    onSecondary = Color.White,
    secondaryContainer = MossLight,
    onSecondaryContainer = ForestDark,
    tertiary = Amber,
    onTertiary = Color.White,
    tertiaryFixedDim = AmberBright,
    tertiaryContainer = AmberLight,
    onTertiaryContainer = Color(0xFF422600),
    background = Cream,
    onBackground = Ink,
    surface = Cream,
    onSurface = Ink,
    surfaceVariant = CreamDeep,
    onSurfaceVariant = InkSoft,
    outline = Color(0xFF747C70),
    outlineVariant = Color(0xFFDAD8CB),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = CreamDeep,
)

/** The rounded corners of cards, buttons and fields. */
private val SpinachShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * The app's colours, text styles and shapes. Screens pick up the user's accessibility settings
 * by using MaterialTheme colours and text styles, so don't hardcode colours or text sizes in
 * a screen.
 *
 * @param darkTheme Whether to use the dark colours.
 * @param accessibility The logged in user's settings (US 01.15.01).
 * @param content What to show in this theme.
 */
@Composable
fun SpinachTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accessibility: AccessibilitySettings = AccessibilitySettings(),
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        accessibility.highContrast -> if (darkTheme) HighContrastDark else HighContrastLight
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val typography = remember(accessibility.textSize) { Typography.scaledBy(accessibility.textSize.scale) }

    // The stretch at the end of a list is not a Compose animation, so it is turned off here
    val overscroll = if (accessibility.reduceMotion) null else LocalOverscrollFactory.current
    CompositionLocalProvider(LocalOverscrollFactory provides overscroll) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = SpinachShapes,
            content = content
        )
    }
}
