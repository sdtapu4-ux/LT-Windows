package com.example.windowmanagerpro

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.database.WindowLayoutEntity
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.LocalAcrylicColors
import com.example.windowmanager.DesktopWindow
import com.example.windowmanager.SnapLayout

@Composable
fun WindowManagerProApp(
    openWindows: List<DesktopWindow>,
    savedLayouts: List<WindowLayoutEntity>,
    windowOpacity: Float,
    windowCornerRadiusDp: Float,
    windowShadowEnabled: Boolean,
    onFocusWindow: (String) -> Unit,
    onSnapWindow: (String, SnapLayout) -> Unit,
    onCloseWindow: (String) -> Unit,
    onSaveCurrentLayout: (name: String) -> Unit,
    onRestoreLayout: (WindowLayoutEntity) -> Unit,
    onDeleteLayout: (String) -> Unit,
    onUpdateAppearance: (opacity: Float, cornerRadiusDp: Float, shadowEnabled: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var op by remember(windowOpacity) { mutableFloatStateOf(windowOpacity) }
    var rad by remember(windowCornerRadiusDp) { mutableFloatStateOf(windowCornerRadiusDp) }
    var shadow by remember(windowShadowEnabled) { mutableStateOf(windowShadowEnabled) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = "Info", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Controls apply to launcher-managed built-in windows only (not arbitrary external Android apps).", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Window Styling", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Transparency: ${(op * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = op, onValueChange = { op = it }, onValueChangeFinished = { onUpdateAppearance(op, rad, shadow) }, valueRange = 0.6f..1.0f)
                    Text("Corner radius: ${rad.toInt()} dp", style = MaterialTheme.typography.labelSmall)
                    Slider(value = rad, onValueChange = { rad = it }, onValueChangeFinished = { onUpdateAppearance(op, rad, shadow) }, valueRange = 0f..24f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Drop shadows", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Switch(checked = shadow, onCheckedChange = { shadow = it; onUpdateAppearance(op, rad, it) })
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Open Windows (${openWindows.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Button(onClick = { showSaveDialog = true }, modifier = Modifier.height(48.dp).testTag("wmpro_save_layout_btn"), shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save layout", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save Layout")
                }
            }
        }

        items(openWindows, key = { it.id }) { w ->
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Window, contentDescription = w.type.title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${w.type.title} (${w.snapLayout.label})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { onFocusWindow(w.id) }, modifier = Modifier.height(48.dp)) { Text("Focus") }
                        IconButton(onClick = { onCloseWindow(w.id) }) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = FluentDanger) }
                    }
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(SnapLayout.LEFT_HALF, SnapLayout.RIGHT_HALF, SnapLayout.TOP_LEFT, SnapLayout.BOTTOM_RIGHT, SnapLayout.FULL, SnapLayout.FLOATING).forEach { snap ->
                            FilterChip(selected = w.snapLayout == snap, onClick = { onSnapWindow(w.id, snap) }, label = { Text(snap.label, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            }
        }

        item { Text("Saved Multi-Window Layouts (${savedLayouts.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
        if (savedLayouts.isEmpty()) item { Text("No saved layouts yet.", style = MaterialTheme.typography.bodySmall) }
        items(savedLayouts, key = { it.id }) { layout ->
            Surface(shape = RoundedCornerShape(12.dp), color = acrylic.panelBackground, border = BorderStroke(1.dp, acrylic.panelBorder), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(layout.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onRestoreLayout(layout) }) { Icon(Icons.Rounded.Restore, contentDescription = "Restore layout") }
                    IconButton(onClick = { onDeleteLayout(layout.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete layout", tint = FluentDanger) }
                }
            }
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Window Layout") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Layout name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) { onSaveCurrentLayout(name.trim()); showSaveDialog = false }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } },
        )
    }
}
