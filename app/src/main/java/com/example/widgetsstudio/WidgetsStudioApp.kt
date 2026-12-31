package com.example.widgetsstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.database.DesktopWidgetConfigEntity
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.LocalAcrylicColors
import java.util.UUID

private val widgetCatalog = listOf(
    "DIGITAL_CLOCK" to "Digital Clock",
    "ANALOG_CLOCK" to "Analog Clock",
    "CALENDAR" to "Calendar Mini",
    "WEATHER" to "Weather (Placeholder)",
    "STICKY_NOTES" to "Sticky Notes Preview",
    "BATTERY" to "Battery Info",
    "STORAGE" to "Storage Info",
    "PLANNER" to "Daily Planner Summary",
    "HABITS" to "Habit Progress",
    "POMODORO" to "Pomodoro Timer",
    "MUSIC" to "Music Controls",
    "RECENT_APPS" to "Recent Apps",
    "SYSTEM_INFO" to "System Info",
    "CUSTOM_TEXT" to "Custom Text Widget",
)

@Composable
fun WidgetsStudioApp(
    widgets: List<DesktopWidgetConfigEntity>,
    onUpsertWidget: (DesktopWidgetConfigEntity) -> Unit,
    onDeleteWidget: (String) -> Unit,
    onClearWidgets: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingWidget by remember { mutableStateOf<DesktopWidgetConfigEntity?>(null) }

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
                    Text(
                        "Launcher-internal Jetpack Compose widgets are stored in Room and customized here (separate from Android home-screen AppWidgets).",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { showAddDialog = true }, modifier = Modifier.weight(1f).height(48.dp).testTag("widgets_add_btn"), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add widget", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Widget (${widgets.size})")
                }
                if (widgets.isNotEmpty()) {
                    IconButton(onClick = { onClearWidgets(); onToast("Cleared widget layout") }) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear all widgets", tint = FluentDanger)
                    }
                }
            }
        }

        if (widgets.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.DashboardCustomize, contentDescription = "Widgets Studio", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Text("No widgets added yet", style = MaterialTheme.typography.titleSmall)
                        Text("Tap Add Widget to build your custom desktop widget board.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        items(widgets, key = { it.id }) { w ->
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color(w.backgroundHex).copy(alpha = w.alpha.coerceIn(0.35f, 1f))), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.title, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("${w.widgetType} • ${w.widthDp.toInt()}×${w.heightDp.toInt()} dp • ${(w.alpha * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                        }
                        IconButton(onClick = { onUpsertWidget(w.copy(isVisible = !w.isVisible, updatedAtMillis = System.currentTimeMillis())) }) {
                            Icon(if (w.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "Toggle visibility", tint = Color.White)
                        }
                        IconButton(onClick = { editingWidget = w }) {
                            Icon(Icons.Rounded.DashboardCustomize, contentDescription = "Style widget", tint = Color.White)
                        }
                        IconButton(onClick = { onDeleteWidget(w.id); onToast("Removed ${w.title}") }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete widget", tint = FluentDanger)
                        }
                    }
                    if (w.customText.isNotBlank()) {
                        Text(w.customText, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Launcher Widget") },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(widgetCatalog) { (type, label) ->
                        Surface(
                            onClick = {
                                val slot = widgets.size
                                onUpsertWidget(
                                    DesktopWidgetConfigEntity(
                                        id = UUID.randomUUID().toString(),
                                        widgetType = type,
                                        title = label,
                                        customText = if (type == "CUSTOM_TEXT") "LT Windows 11 Launcher v3.0" else if (type == "WEATHER") "Connect an optional weather provider" else "",
                                        xDp = 16f + (slot % 2) * 170f,
                                        yDp = 120f + (slot / 2) * 120f,
                                    )
                                )
                                showAddDialog = false
                                onToast("Added $label widget")
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = acrylic.panelBackground,
                            border = BorderStroke(1.dp, acrylic.panelBorder),
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddDialog = false }) { Text("Close") } },
        )
    }

    editingWidget?.let { w ->
        val colors = listOf(0xFF1E293BL, 0xFF0F172AL, 0xFF1D4ED8L, 0xFF047857L, 0xFF6D28D9L, 0xFFBE123CL)
        var width by remember(w.id) { mutableStateOf(w.widthDp) }
        var height by remember(w.id) { mutableStateOf(w.heightDp) }
        var alpha by remember(w.id) { mutableStateOf(w.alpha) }
        var bg by remember(w.id) { mutableStateOf(w.backgroundHex) }
        var customText by remember(w.id) { mutableStateOf(w.customText) }

        AlertDialog(
            onDismissRequest = { editingWidget = null },
            title = { Text("Customize ${w.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = customText, onValueChange = { customText = it }, label = { Text("Widget text / note") }, modifier = Modifier.fillMaxWidth())
                    Text("Width: ${width.toInt()} dp", style = MaterialTheme.typography.labelSmall)
                    Slider(value = width, onValueChange = { width = it }, valueRange = 120f..360f)
                    Text("Height: ${height.toInt()} dp", style = MaterialTheme.typography.labelSmall)
                    Slider(value = height, onValueChange = { height = it }, valueRange = 80f..260f)
                    Text("Opacity: ${(alpha * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = alpha, onValueChange = { alpha = it }, valueRange = 0.4f..1.0f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colors.forEach { hex ->
                            Box(
                                modifier = Modifier.minimumInteractiveComponentSize().size(28.dp).clip(CircleShape).background(Color(hex)).clickable { bg = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpsertWidget(w.copy(widthDp = width, heightDp = height, alpha = alpha, backgroundHex = bg, customText = customText, updatedAtMillis = System.currentTimeMillis()))
                    editingWidget = null
                    onToast("Widget updated")
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingWidget = null }) { Text("Cancel") } },
        )
    }
}
