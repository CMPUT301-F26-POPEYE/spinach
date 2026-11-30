package com.example.spinach

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.spinach.AccessibilitySettings.TextSize
import com.example.spinach.ui.AccessibilityContent
import com.example.spinach.ui.theme.SpinachTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "build the accessibility menu (#95)"

/** Tests the accessibility page on a device (US 01.15.01). */
@RunWith(AndroidJUnit4::class)
class AccessibilityUiTest {

    /** Shows the screens and taps on them. */
    @get:Rule
    val compose = createComposeRule()

    /** The settings the page is using now. */
    private var settings by mutableStateOf(AccessibilitySettings())

    /** Shows the accessibility page in the app's theme. */
    private fun showMenu() = compose.setContent {
        SpinachTheme(accessibility = settings) {
            AccessibilityContent(settings = settings, status = "", onChange = { settings = it })
        }
    }

    /** Scrolls to a control and taps it. */
    private fun tap(description: String) =
        compose.onNodeWithContentDescription(description, substring = true).performScrollTo().performClick()

    /** Every control changes its setting and reset puts them back. */
    @Test
    fun everyControlChangesItsSettingAndResetPutsThemBack() {
        showMenu()
        tap("Extra large text size")
        tap("High contrast")
        tap("Reduce motion")
        compose.runOnIdle { assertEquals(AccessibilitySettings(TextSize.EXTRA_LARGE, true, true), settings) }
        compose.onNodeWithContentDescription("Extra large text size").assertIsSelected()
        compose.onNodeWithContentDescription("High contrast", substring = true).assertIsOn()

        tap("Reset")
        compose.runOnIdle { assertEquals(AccessibilitySettings(), settings) }
        compose.onNodeWithContentDescription("Default text size").assertIsSelected()
        compose.onNodeWithContentDescription("Reduce motion", substring = true).assertIsOff()
    }

    /**
     * Every control has a description and is at least 48dp.
     * The smallest text makes the smallest controls.
     */
    @Test
    fun everyControlHasADescriptionAndIsAtLeast48dp() {
        settings = AccessibilitySettings(textSize = TextSize.SMALL)
        showMenu()
        val controls = compose.onAllNodes(hasClickAction())
        val count = controls.fetchSemanticsNodes().size
        assertEquals(7, count) // 4 text sizes, 2 switches and Reset
        for (i in 0 until count) {
            controls[i].assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
            controls[i].assertHeightIsAtLeast(48.dp)
        }
    }

    /**
     * Settings reach screens and dialogs straight away.
     * Dialogs are separate windows, so check they change too, and without being reopened.
     */
    @Test
    fun settingsReachScreensAndDialogsStraightAway() {
        var screenSize = 0f
        var dialogSize = 0f
        var dialogText = Color.Unspecified
        var screenText = Color.Unspecified
        compose.setContent {
            SpinachTheme(accessibility = settings) {
                Column {
                    screenSize = MaterialTheme.typography.bodyLarge.fontSize.value
                    screenText = MaterialTheme.colorScheme.primary
                }
                AlertDialog(
                    onDismissRequest = {},
                    confirmButton = {},
                    text = {
                        dialogSize = MaterialTheme.typography.bodyLarge.fontSize.value
                        dialogText = MaterialTheme.colorScheme.primary
                        Text("Dialog")
                    },
                )
            }
        }
        compose.runOnIdle { assertEquals(16f, dialogSize, 0.01f) }

        settings = AccessibilitySettings(TextSize.EXTRA_LARGE, highContrast = true)
        compose.runOnIdle {
            assertEquals(24f, screenSize, 0.01f)
            assertEquals(24f, dialogSize, 0.01f)
            assertEquals(screenText, dialogText)
        }
    }
}
