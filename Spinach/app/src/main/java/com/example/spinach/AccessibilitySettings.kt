package com.example.spinach

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "build the accessibility menu (#95)"

/**
 * How one user wants the app to look and move (US 01.15.01). Saved on their [User] document.
 * To change a setting, replace [User.accessibility] with a copy, so the screens see a new value.
 * The properties are var with defaults only so Firestore can read them back.
 *
 * @property textSize How much bigger or smaller text is drawn.
 * @property highContrast Whether to use the high contrast colours.
 * @property reduceMotion Whether to skip animations.
 */
data class AccessibilitySettings(
    var textSize: TextSize = TextSize.DEFAULT,
    var highContrast: Boolean = false,
    var reduceMotion: Boolean = false,
) {
    /**
     * The text sizes a user can pick. Each one is applied on top of the phone's own font size.
     *
     * @property label The name shown in the menu.
     * @property scale What every text size in the theme is multiplied by.
     */
    enum class TextSize(val label: String, val scale: Float) {
        SMALL("Small", 0.85f),
        DEFAULT("Default", 1f),
        LARGE("Large", 1.25f),
        EXTRA_LARGE("Extra large", 1.5f),
    }
}
