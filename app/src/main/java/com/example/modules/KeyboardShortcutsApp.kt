package com.example.modules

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.commonui.SettingsSectionCard
import com.example.ui.theme.JetBrainsMonoFontFamily

private data class ShortcutDoc(val keys: String, val action: String)

private val ShortcutList = listOf(
    ShortcutDoc("Ctrl + Space", "Toggle Start Menu"),
    ShortcutDoc("Ctrl + F", "Open Smart Search"),
    ShortcutDoc("Alt + Tab / Ctrl + Tab", "Toggle Task View & Virtual Desktops"),
    ShortcutDoc("Ctrl + D / Win + D", "Show Desktop (minimize all windows)"),
    ShortcutDoc("Ctrl + N", "Create & open LT Sticky Notes"),
    ShortcutDoc("Ctrl + Shift + N", "Open File Explorer (New Folder)"),
    ShortcutDoc("Ctrl + E", "Open File Explorer"),
    ShortcutDoc("Ctrl + B / Ctrl + L", "Open LT Browser"),
    ShortcutDoc("Ctrl + I", "Open Settings"),
    ShortcutDoc("Ctrl + Shift + Esc", "Open LT Task Manager"),
    ShortcutDoc("Ctrl + W", "Close focused window"),
    ShortcutDoc("Esc", "Close active overlay or minimize focused window"),
    ShortcutDoc("Ctrl + Left / Right", "Snap window Left / Right half"),
    ShortcutDoc("Ctrl + Up", "Maximize focused window"),
    ShortcutDoc("Ctrl + Down", "Restore / Float focused window"),
    ShortcutDoc("Ctrl + Alt + 1..4", "Switch Virtual Desktop 1–4"),
)

@Composable
fun KeyboardShortcutsApp(
    enabled: Boolean,
    onSetEnabled: (Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("keyboard_shortcuts_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SettingsSectionCard(title = "Physical Keyboard Support") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable Hardware Shortcuts", style = MaterialTheme.typography.bodyMedium)
                        Text("Works with Bluetooth, USB, tablet & Chromebook keyboards.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = enabled, onCheckedChange = onSetEnabled)
                }
            }
        }

        items(ShortcutList) { sc ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(sc.action, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            sc.keys,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }
}
