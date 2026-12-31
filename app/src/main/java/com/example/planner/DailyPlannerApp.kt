package com.example.planner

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.database.PlannerTaskEntity
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.LocalAcrylicColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun DailyPlannerApp(
    tasks: List<PlannerTaskEntity>,
    onUpsertTask: (PlannerTaskEntity) -> Unit,
    onDeleteTask: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val categories = remember { listOf("All", "Study", "Work", "Personal", "Development", "Other") }
    var viewTab by remember { mutableStateOf("Today") } // Today, Upcoming, Overdue, Completed, All
    var selectedCategory by remember { mutableStateOf("All") }
    var query by remember { mutableStateOf("") }
    var editingTask by remember { mutableStateOf<PlannerTaskEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val todayTasks = remember(tasks, todayIso) { tasks.filter { it.dueDateIso == todayIso } }
    val todayDone = todayTasks.count { it.isCompleted }
    val todayProgress = if (todayTasks.isEmpty()) 0f else todayDone.toFloat() / todayTasks.size.toFloat()

    val filtered = remember(tasks, viewTab, selectedCategory, query, todayIso) {
        tasks.filter { t ->
            val tabOk = when (viewTab) {
                "Today" -> t.dueDateIso == todayIso
                "Upcoming" -> !t.isCompleted && t.dueDateIso > todayIso
                "Overdue" -> !t.isCompleted && t.dueDateIso < todayIso
                "Completed" -> t.isCompleted
                else -> true
            }
            val catOk = selectedCategory == "All" || t.category.equals(selectedCategory, ignoreCase = true)
            val qOk = query.isBlank() || t.title.contains(query, true) || t.notes.contains(query, true)
            tabOk && catOk && qOk
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingTask = null; showEditor = true },
                modifier = Modifier.testTag("planner_add_task_fab"),
            ) { Icon(Icons.Rounded.Add, contentDescription = "Add task") }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(14.dp)) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, acrylic.panelBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EventNote, contentDescription = "Daily Planner", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Today ($todayIso)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("$todayDone / ${todayTasks.size} done", style = MaterialTheme.typography.labelMedium, color = FluentSuccess)
                    }
                    LinearProgressIndicator(progress = { todayProgress }, modifier = Modifier.fillMaxWidth().height(8.dp), color = FluentSuccess)
                    val overdueCount = tasks.count { !it.isCompleted && it.dueDateIso < todayIso }
                    val upcomingCount = tasks.count { !it.isCompleted && it.dueDateIso > todayIso }
                    Text("Overdue: $overdueCount • Upcoming: $upcomingCount • Total: ${tasks.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search tasks...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )

            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Today", "Upcoming", "Overdue", "Completed", "All").forEach { tab ->
                    FilterChip(selected = viewTab == tab, onClick = { viewTab = tab }, label = { Text(tab) })
                }
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { cat ->
                    FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat, style = MaterialTheme.typography.labelSmall) })
                }
            }

            Spacer(Modifier.height(6.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 80.dp),
            ) {
                if (filtered.isEmpty()) {
                    item { Text("No tasks in \"$viewTab\". Tap + to add one.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(filtered, key = { it.id }) { task ->
                    val prioColor = when (task.priority) {
                        "High" -> FluentDanger
                        "Low" -> FluentSuccess
                        else -> FluentAmber
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = acrylic.panelBackground,
                        border = BorderStroke(1.dp, acrylic.panelBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 6.dp, bottom = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = task.isCompleted,
                                onCheckedChange = { done ->
                                    onUpsertTask(task.copy(isCompleted = done, completedAtMillis = if (done) System.currentTimeMillis() else null))
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (task.notes.isNotBlank()) {
                                    Text(task.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(task.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text("• ${task.priority}", style = MaterialTheme.typography.labelSmall, color = prioColor)
                                    Text("• ${task.dueDateIso}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { editingTask = task; showEditor = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit task")
                            }
                            IconButton(onClick = { onDeleteTask(task.id); onToast("Task deleted") }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = FluentDanger)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        val base = editingTask
        var title by remember(base?.id) { mutableStateOf(base?.title ?: "") }
        var notes by remember(base?.id) { mutableStateOf(base?.notes ?: "") }
        var due by remember(base?.id) { mutableStateOf(base?.dueDateIso ?: todayIso) }
        var cat by remember(base?.id) { mutableStateOf(base?.category ?: "Personal") }
        var prio by remember(base?.id) { mutableStateOf(base?.priority ?: "Medium") }
        var rem by remember(base?.id) { mutableStateOf(base?.reminderEnabled ?: false) }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (base == null) "New Task" else "Edit Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("planner_title_input"))
                    OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Due date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Study", "Work", "Personal", "Development", "Other").forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("High", "Medium", "Low").forEach { p ->
                            FilterChip(selected = prio == p, onClick = { prio = p }, label = { Text(p) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Optional reminder flag", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Switch(checked = rem, onCheckedChange = { rem = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onUpsertTask(
                            PlannerTaskEntity(
                                id = base?.id ?: UUID.randomUUID().toString(),
                                title = title.trim(),
                                notes = notes.trim(),
                                category = cat,
                                priority = prio,
                                dueDateIso = due.trim().ifBlank { todayIso },
                                isCompleted = base?.isCompleted ?: false,
                                completedAtMillis = base?.completedAtMillis,
                                reminderEnabled = rem,
                                createdAtMillis = base?.createdAtMillis ?: System.currentTimeMillis(),
                            )
                        )
                        showEditor = false
                        onToast("Task saved")
                    }
                }, modifier = Modifier.testTag("planner_save_task_btn")) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Cancel") } },
        )
    }
}
