package com.example.timeline

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timeline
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.database.DesktopTimelineEntity
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentPurple
import com.example.ui.theme.LocalAcrylicColors
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DesktopTimelineApp(
    entries: List<DesktopTimelineEntity>,
    trackingEnabled: Boolean,
    onToggleTracking: (Boolean) -> Unit,
    onRestoreSnapshot: (String) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val acrylic = LocalAcrylicColors.current
    var selectedCategory by remember { mutableStateOf("All") }
    var dateFilter by remember { mutableStateOf("All") } // All, Today, 7d
    var searchQuery by remember { mutableStateOf("") }
    var selectedEntry by remember { mutableStateOf<DesktopTimelineEntity?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    val categories = remember { listOf("All", "Profile", "Wallpaper", "Shortcut", "Workspace", "Theme", "Taskbar", "App", "Note") }

    val filtered = remember(entries, selectedCategory, dateFilter, searchQuery) {
        val now = System.currentTimeMillis()
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val sevenDaysAgo = now - 7L * 24L * 60L * 60L * 1000L

        entries.filter { e ->
            val catOk = selectedCategory == "All" || e.category.equals(selectedCategory, ignoreCase = true)
            val dateOk = when (dateFilter) {
                "Today" -> e.timestampMillis >= startOfToday
                "7d" -> e.timestampMillis >= sevenDaysAgo
                else -> true
            }
            val qOk = searchQuery.isBlank() ||
                e.title.contains(searchQuery, ignoreCase = true) ||
                e.detail.contains(searchQuery, ignoreCase = true) ||
                e.category.contains(searchQuery, ignoreCase = true)
            catOk && dateOk && qOk
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                val arr = JSONArray().apply {
                    filtered.forEach { e ->
                        put(JSONObject().apply {
                            put("id", e.id)
                            put("category", e.category)
                            put("title", e.title)
                            put("detail", e.detail)
                            put("timestampMillis", e.timestampMillis)
                            put("hasSnapshot", e.snapshotJson != null)
                        })
                    }
                }
                context.contentResolver.openOutputStream(uri)?.use { it.write(arr.toString(2).toByteArray(Charsets.UTF_8)) }
                statusNotice = "Exported ${filtered.size} timeline entries as JSON."
            }.onFailure { statusNotice = "Export failed." }
        }
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            runCatching {
                val txt = buildString {
                    appendLine("LT Windows 11 Launcher — Desktop Timeline")
                    filtered.forEach { e ->
                        appendLine("[${dateFmt.format(Date(e.timestampMillis))}] (${e.category}) ${e.title} — ${e.detail}")
                    }
                }
                context.contentResolver.openOutputStream(uri)?.use { it.write(txt.toByteArray(Charsets.UTF_8)) }
                statusNotice = "Exported ${filtered.size} timeline entries as TXT."
            }.onFailure { statusNotice = "Export failed." }
        }
    }

    Column(modifier = modifier.fillMaxSize().padding(14.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground),
            border = BorderStroke(1.dp, acrylic.panelBorder),
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Timeline, contentDescription = "Timeline", tint = FluentPurple, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Track Desktop Changes", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Local Room log with optional snapshots", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = trackingEnabled,
                    onCheckedChange = onToggleTracking,
                    modifier = Modifier.testTag("timeline_tracking_switch"),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search timeline events...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("timeline_search_input"),
            shape = RoundedCornerShape(12.dp),
        )

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("All", "Today", "7d").forEach { d ->
                FilterChip(
                    selected = dateFilter == d,
                    onClick = { dateFilter = d },
                    label = { Text(if (d == "7d") "Last 7d" else d) },
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { exportJsonLauncher.launch("LT_Timeline.json") }) {
                Icon(Icons.Rounded.Download, contentDescription = "Export JSON")
            }
            TextButton(onClick = { exportTxtLauncher.launch("LT_Timeline.txt") }) {
                Text("TXT")
            }
            if (entries.isNotEmpty()) {
                IconButton(onClick = { confirmClear = true }, modifier = Modifier.testTag("timeline_clear_btn")) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear timeline", tint = FluentDanger)
                }
            }
        }

        statusNotice?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = acrylic.panelBackground,
                border = BorderStroke(1.dp, acrylic.panelBorder),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No timeline events match", style = MaterialTheme.typography.titleSmall)
                    Text("Switch a workspace, wallpaper, or theme to record events.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
            ) {
                items(filtered, key = { it.id }) { item ->
                    Surface(
                        onClick = { selectedEntry = item },
                        shape = RoundedCornerShape(12.dp),
                        color = acrylic.panelBackground,
                        border = BorderStroke(1.dp, acrylic.panelBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (item.detail.isNotBlank()) {
                                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Text("${item.category} • ${dateFmt.format(Date(item.timestampMillis))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (item.snapshotJson != null) {
                                IconButton(onClick = {
                                    onRestoreSnapshot(item.snapshotJson)
                                    statusNotice = "Restored snapshot: ${item.title}"
                                }) {
                                    Icon(Icons.Rounded.Restore, contentDescription = "Restore snapshot", tint = FluentPurple)
                                }
                            }
                            IconButton(onClick = { onDeleteEntry(item.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", tint = FluentDanger)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { selectedEntry = null },
            title = { Text(entry.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Category: ${entry.category}", style = MaterialTheme.typography.labelMedium)
                    Text("Time: ${dateFmt.format(Date(entry.timestampMillis))}", style = MaterialTheme.typography.labelSmall)
                    if (entry.detail.isNotBlank()) Text(entry.detail, style = MaterialTheme.typography.bodySmall)
                    if (entry.snapshotJson != null) {
                        Spacer(Modifier.height(4.dp))
                        Text("This entry includes a restorable desktop layout snapshot.", style = MaterialTheme.typography.labelSmall, color = FluentPurple)
                    }
                }
            },
            confirmButton = {
                if (entry.snapshotJson != null) {
                    Button(onClick = {
                        onRestoreSnapshot(entry.snapshotJson)
                        statusNotice = "Restored snapshot: ${entry.title}"
                        selectedEntry = null
                    }) { Text("Restore Snapshot") }
                } else {
                    TextButton(onClick = { selectedEntry = null }) { Text("Close") }
                }
            },
            dismissButton = {
                if (entry.snapshotJson != null) {
                    TextButton(onClick = { selectedEntry = null }) { Text("Close") }
                }
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear Desktop Timeline?") },
            text = { Text("Delete all recorded timeline entries? This does not change your current desktop layout.") },
            confirmButton = {
                OutlinedButton(onClick = {
                    onClearAll()
                    confirmClear = false
                }) { Text("Clear All", color = FluentDanger) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}
