package com.example.spinach.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.spinach.AccessibilitySettings
import com.example.spinach.AccessibilitySettings.TextSize
import com.example.spinach.User
import com.example.spinach.UserRepository
import com.example.spinach.ui.theme.SpinachTheme

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "build the accessibility menu (#95)"

/** The smallest a tappable control may be (US 01.15.01). */
private val MinTouchTarget = 48.dp

/**
 * AccessibilityScreen
 * Lets the user change text size, contrast and motion. A change shows straight away and is
 * saved on their [User] document. If the save fails, it goes back to what was last saved.
 *
 * To cover:
 * - US 01.15.01 As an entrant, I want to open an accessibility menu so that I can adjust the
 *   app to my visual and motor needs.
 *
 * @param user The logged in user, whose settings are changed and saved.
 * @param settings The settings the app is using now.
 * @param onSettingsChange Called with the new settings, so the caller can apply them to the app.
 */
@Composable
fun AccessibilityScreen(
    user: User,
    settings: AccessibilitySettings,
    onSettingsChange: (AccessibilitySettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    var lastSaved by remember(user) { mutableStateOf(user.accessibility) }
    var status by remember(user) { mutableStateOf("") }

    // The controls stay on while saving, because a save only finishes once the phone is online
    fun change(new: AccessibilitySettings) {
        user.accessibility = new
        onSettingsChange(new)
        status = ""
        UserRepository().save(user)
            .addOnSuccessListener { lastSaved = new }
            .addOnFailureListener {
                // a newer change is left alone, its own save decides what happens to it
                if (user.accessibility === new) {
                    user.accessibility = lastSaved
                    onSettingsChange(lastSaved)
                    status = "Could not save: ${it.message ?: "unknown error"}"
                }
            }
    }

    AccessibilityContent(settings = settings, status = status, onChange = { change(it) }, modifier = modifier)
}

/** The accessibility settings page. No Firebase in here, so it can be previewed and tested. */
@Composable
fun AccessibilityContent(
    settings: AccessibilitySettings,
    status: String,
    onChange: (AccessibilitySettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PageTitle("Accessibility")
        Text("Changes apply to the whole app and are saved to your profile.")

        Text(
            "Text size",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Column(modifier = Modifier.selectableGroup()) {
            TextSize.entries.forEach { size ->
                TextSizeOption(
                    size = size,
                    selected = size == settings.textSize,
                    onClick = { onChange(settings.copy(textSize = size)) },
                )
            }
        }

        HorizontalDivider()
        SettingSwitch(
            label = "High contrast",
            explanation = "Stronger colours that are easier to tell apart",
            checked = settings.highContrast,
            onChange = { onChange(settings.copy(highContrast = it)) },
        )
        SettingSwitch(
            label = "Reduce motion",
            explanation = "Turns off animations",
            checked = settings.reduceMotion,
            onChange = { onChange(settings.copy(reduceMotion = it)) },
        )

        HorizontalDivider()
        OutlinedButton(
            onClick = { onChange(AccessibilitySettings()) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget)
                .semantics { contentDescription = "Reset accessibility settings to defaults" },
        ) {
            Text("Reset to Defaults")
        }
        // TalkBack reads this out when it changes
        Text(
            status,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/** One text size choice. The whole row is one control, so it is easy to tap and TalkBack reads it once. */
@Composable
private fun TextSizeOption(size: TextSize, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "${size.label} text size" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(size.label, modifier = Modifier.padding(start = 12.dp))
    }
}

/** A setting that can be turned on or off. The whole row is one control, like the text sizes. */
@Composable
private fun SettingSwitch(
    label: String,
    explanation: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .semantics { contentDescription = "$label. $explanation" },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label)
            Text(explanation, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Android Studio preview: accessibility, with sample data. */
@Preview(showBackground = true)
@Composable
private fun AccessibilityPreview() {
    SpinachTheme {
        AccessibilityContent(settings = AccessibilitySettings(), status = "", onChange = {})
    }
}

/** Android Studio preview: accessibility large high contrast, with sample data. */
@Preview(showBackground = true)
@Composable
private fun AccessibilityLargeHighContrastPreview() {
    val settings = AccessibilitySettings(textSize = TextSize.EXTRA_LARGE, highContrast = true)
    SpinachTheme(accessibility = settings) {
        Surface {
            AccessibilityContent(settings = settings, status = "", onChange = {})
        }
    }
}
