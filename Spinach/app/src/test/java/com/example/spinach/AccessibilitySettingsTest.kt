package com.example.spinach

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.spinach.AccessibilitySettings.TextSize
import com.example.spinach.ui.theme.HighContrastDark
import com.example.spinach.ui.theme.HighContrastLight
import com.example.spinach.ui.theme.Typography
import com.example.spinach.ui.theme.scaledBy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "build the accessibility menu (#95)"

/** Tests the accessibility settings, the theme they change and the motion setting (US 01.15.01). */
class AccessibilitySettingsTest {

    /**
     * Defaults change nothing.
     * Reset to Defaults uses these, and so does a profile saved before the settings existed.
     */
    @Test
    fun defaultsChangeNothing() {
        val settings = User.newAccount("u1", "sam", User.Role.ENTRANT).accessibility
        assertEquals(TextSize.DEFAULT, settings.textSize)
        assertEquals(1f, settings.textSize.scale, 0f)
        assertFalse(settings.highContrast)
        assertFalse(settings.reduceMotion)
    }

    /** The four text sizes get bigger in order. */
    @Test
    fun theFourTextSizesGetBiggerInOrder() {
        assertEquals(listOf("Small", "Default", "Large", "Extra large"), TextSize.entries.map { it.label })
        val scales = TextSize.entries.map { it.scale }
        assertEquals(scales.sorted().distinct(), scales)
    }

    /**
     * Clear profile resets settings.
     * US 01.08.01: deleting the profile also clears these settings.
     */
    @Test
    fun clearProfileResetsSettings() {
        val user = User(id = "u1", accessibility = AccessibilitySettings(TextSize.LARGE, true, true))
        user.clearProfile()
        assertEquals(AccessibilitySettings(), user.accessibility)
    }

    /** Text size scales small and large styles. */
    @Test
    fun textSizeScalesSmallAndLargeStyles() {
        val scaled = Typography.scaledBy(TextSize.EXTRA_LARGE.scale)
        val pairs = listOf(
            Typography.titleLarge to scaled.titleLarge,
            Typography.titleSmall to scaled.titleSmall,
            Typography.bodyLarge to scaled.bodyLarge,
            Typography.bodySmall to scaled.bodySmall,
            Typography.labelLarge to scaled.labelLarge,
        )
        for ((before, after) in pairs) {
            assertEquals(before.fontSize.value * 1.5f, after.fontSize.value, 0.01f)
            assertEquals(before.lineHeight.value * 1.5f, after.lineHeight.value, 0.01f)
        }
    }

    /** High contrast text is at least seven to one. */
    @Test
    fun highContrastTextIsAtLeastSevenToOne() {
        for (scheme in listOf(HighContrastLight, HighContrastDark)) {
            for ((text, background) in textPairs(scheme)) {
                val ratio = contrast(text, background)
                assertTrue("$text on $background is only $ratio", ratio >= 7f)
            }
        }
    }

    /** Reduce motion stops animations. */
    @Test
    fun reduceMotionStopsAnimations() {
        val motion = AppMotionScale()
        assertEquals(1f, motion.scaleFactor, 0f)
        motion.reduceMotion = true
        assertEquals(0f, motion.scaleFactor, 0f)
    }

    /**
     * The phone's own animation setting still counts.
     * Turning Reduce motion off must not turn animations back on if the phone has them off.
     */
    @Test
    fun thePhonesOwnAnimationSettingStillCounts() {
        val motion = AppMotionScale()
        motion.systemScale = 0f
        assertEquals(0f, motion.scaleFactor, 0f)
    }

    /** Each text colour in the scheme with the background it is shown on. */
    private fun textPairs(s: ColorScheme): List<Pair<Color, Color>> {
        val surfaces = listOf(
            s.background, s.surface, s.surfaceVariant, s.surfaceBright, s.surfaceDim,
            s.surfaceContainerLowest, s.surfaceContainerLow, s.surfaceContainer,
            s.surfaceContainerHigh, s.surfaceContainerHighest,
        )
        // buttons, links, hints and error messages are drawn straight on these surfaces
        val onAnySurface = listOf(s.onBackground, s.onSurface, s.onSurfaceVariant, s.primary, s.error)
        return surfaces.flatMap { surface -> onAnySurface.map { it to surface } } + listOf(
            s.onPrimary to s.primary,
            s.onSecondary to s.secondary,
            s.onTertiary to s.tertiary,
            s.onError to s.error,
            s.onPrimaryContainer to s.primaryContainer,
            s.onSecondaryContainer to s.secondaryContainer,
            s.onTertiaryContainer to s.tertiaryContainer,
            s.onErrorContainer to s.errorContainer,
            s.inverseOnSurface to s.inverseSurface,
        )
    }

    /** The WCAG contrast ratio, from 1 (the same colour) to 21 (black on white). */
    private fun contrast(a: Color, b: Color): Float {
        val lighter = maxOf(a.luminance(), b.luminance())
        val darker = minOf(a.luminance(), b.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
