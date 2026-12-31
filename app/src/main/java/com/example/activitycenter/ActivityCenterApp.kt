package com.example.activitycenter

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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.database.ActivityLogEntity
import com.example.ui.theme.FluentDanger
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ActivityCenterApp(
    logs: List<ActivityLogEntity>,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var dateRange by remember { mutableStateOf("All") }
    var selectedItem by remember { mutableStateOf<ActivityLogEntity?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    val categories = listOf("All", "Apps", "Notes", "Profiles", "Settings", "Files", "Focus", "Nearby")
    val dateFilters = listOf("All", "Today", "Last 7d")

    val filtered = remember(logs, query, category, dateRange) {
        val q = query.trim().lowercase()
        val now = System.currentTimeMillis()
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val sevenDaysAgo = now - 7L * 24 * 60 * 60 * 1000
        logs.filter { log ->
            val catOk = category == "All" || log.category.equals(category, ignoreCase = true)
            val dateOk = when (dateRange) {
                "Today" -> log.timestampMillis >= todayStart
                "Last 7d" -> log.timestampMillis >= sevenDaysAgo
                else -> true
            }
            val qOk = q.isEmpty() || log.title.lowercase().contains(q) || log.detail.lowercase().contains(q) || log.category.lowercase().contains(q)
            catOk && dateOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp).testTag("activity_center_app")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search activity history...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                enabled = logs.isNotEmpty(),
                onClick = { confirmClear = true },
            ) {
                Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear")
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { cat ->
                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            dateFilters.forEach { df ->
                FilterChip(selected = dateRange == df, onClick = { dateRange = df }, label = { Text(df) })
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Local Activity (${filtered.size}) • Stored strictly on device", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered, key = { it.id }) { log ->
                val dateStr = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(log.timestampMillis))
                Surface(
                    onClick = { selectedItem = log },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(log.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                                Text(log.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                            if (log.detail.isNotBlank()) {
                                Text(log.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                        }
                        IconButton(onClick = { onDeleteItem(log.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete activity", tint = FluentDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    val item = selectedItem
    if (item != null) {
        val dateStr = SimpleDateFormat("EEEE, MMM d, yyyy • h:mm:ss a", Locale.getDefault()).format(Date(item.timestampMillis))
        AlertDialog(
            onDismissRequest = { selectedItem = null },
            title = { Text(item.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Category: ${item.category}", style = MaterialTheme.typography.bodySmall)
                    if (item.detail.isNotBlank()) Text("Detail: ${item.detail}", style = MaterialTheme.typography.bodySmall)
                    Text("Time: $dateStr", style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = { TextButton(onClick = { selectedItem = null }) { Text("Close") } },
            dismissButton = {
                TextButton(onClick = { onDeleteItem(item.id); selectedItem = null }) {
                    Text("Delete", color = FluentDanger)
                }
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear Activity History?") },
            text = { Text("This deletes all local launcher activity entries stored in Room.") },
            confirmButton = {
                Button(onClick = { onClearAll(); confirmClear = false }) { Text("Clear All") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
        )
    }
}
