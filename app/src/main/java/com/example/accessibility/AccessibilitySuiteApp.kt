package com.example.accessibility

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.datastore.IconSizePreset
import com.example.datastore.LauncherSettings
import com.example.ui.theme.LocalAcrylicColors

@Composable
fun AccessibilitySuiteApp(
    settings: LauncherSettings,
    onSaveA11y: (fontScale: Float, highContrast: Boolean, reducedMotion: Boolean, simplifiedDesktop: Boolean, largeTouch: Boolean, visibleFocus: Boolean) -> Unit,
    onSetIconSize: (IconSizePreset) -> Unit,
    onSetAnimationsEnabled: (Boolean) -> Unit,
    onSetKeyboardShortcutsEnabled: (Boolean) -> Unit,
    onOpenKeyboardGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current
    var fontScale by remember(settings.a11yFontScale) { mutableFloatStateOf(settings.a11yFontScale) }
    var highContrast by remember(settings.a11yHighContrast) { mutableStateOf(settings.a11yHighContrast) }
    var reducedMotion by remember(settings.a11yReducedMotion) { mutableStateOf(settings.a11yReducedMotion) }
    var simplified by remember(settings.a11ySimplifiedDesktop) { mutableStateOf(settings.a11ySimplifiedDesktop) }
    var largeTouch by remember(settings.a11yLargeTouchTargets) { mutableStateOf(settings.a11yLargeTouchTargets) }
    var visibleFocus by remember(settings.a11yVisibleFocus) { mutableStateOf(settings.a11yVisibleFocus) }

    fun persist() = onSaveA11y(fontScale, highContrast, reducedMotion, simplified, largeTouch, visibleFocus)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccessibilityNew, contentDescription = "Accessibility Suite", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("LT Accessibility Suite", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Uses Compose Semantics & Material patterns — no invasive AccessibilityService permission required.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Display & Text", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Text Scale: ${(fontScale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(value = fontScale, onValueChange = { fontScale = it }, onValueChangeFinished = { persist() }, valueRange = 0.85f..1.45f, modifier = Modifier.testTag("a11y_font_slider"))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSetIconSize(IconSizePreset.MEDIUM) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Standard Icons") }
                        OutlinedButton(onClick = { onSetIconSize(IconSizePreset.LARGE) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Large Icons") }
                    }
                    A11yToggleRow("High Contrast Mode", highContrast) { highContrast = it; persist() }
                    A11yToggleRow("Reduced Motion", reducedMotion) { reducedMotion = it; onSetAnimationsEnabled(!it); persist() }
                    A11yToggleRow("Simplified Desktop", simplified) { simplified = it; persist() }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Interaction & Navigation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    A11yToggleRow("Increased Touch Targets", largeTouch) { largeTouch = it; persist() }
                    A11yToggleRow("Visible Focus Indicators", visibleFocus) { visibleFocus = it; persist() }
                    A11yToggleRow("Physical Keyboard Shortcuts", settings.keyboardShortcutsEnabled) { onSetKeyboardShortcutsEnabled(it) }
                    OutlinedButton(onClick = onOpenKeyboardGuide, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Open Keyboard Shortcuts Guide")
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(12.dp), color = acrylic.panelBackground, border = BorderStroke(1.dp, acrylic.panelBorder)) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = "System note", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("LT Launcher respects system TalkBack, font scaling, and dark/light preferences automatically.", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun A11yToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
