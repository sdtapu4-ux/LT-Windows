package com.example.habits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.example.database.HabitCheckinEntity
import com.example.database.HabitEntity
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.LocalAcrylicColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun HabitTrackerApp(
    habits: List<HabitEntity>,
    checkins: List<HabitCheckinEntity>,
    onUpsertHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onToggleCheckin: (habitId: String, dateIso: String, completed: Boolean) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val dayShortFmt = remember { SimpleDateFormat("EEE", Locale.US) }
    val todayIso = remember { dateFmt.format(Date()) }
    val last7Days = remember {
        (6 downTo 0).map { offset ->
            Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }.let {
                dateFmt.format(it.time) to dayShortFmt.format(it.time).take(2)
            }
        }
    }

    var filter by remember { mutableStateOf("Active") } // Active, Paused, Archived
    var showCreate by remember { mutableStateOf(false) }

    val checkinMap = remember(checkins) { checkins.groupBy { it.habitId }.mapValues { e -> e.value.map { it.dateIso }.toSet() } }
    val visibleHabits = remember(habits, filter) {
        when (filter) {
            "Paused" -> habits.filter { it.isPaused && !it.isArchived }
            "Archived" -> habits.filter { it.isArchived }
            else -> habits.filter { !it.isPaused && !it.isArchived }
        }
    }

    val activeHabits = habits.filter { !it.isPaused && !it.isArchived }
    val doneToday = activeHabits.count { checkinMap[it.id]?.contains(todayIso) == true }
    val todayPct = if (activeHabits.isEmpty()) 0f else doneToday.toFloat() / activeHabits.size.toFloat()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }, modifier = Modifier.testTag("habit_add_fab")) {
                Icon(Icons.Rounded.Add, contentDescription = "Create habit")
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(14.dp)) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = FluentSuccess.copy(alpha = 0.14f)),
                border = BorderStroke(1.dp, acrylic.panelBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.TrackChanges, contentDescription = "Habits", tint = FluentSuccess, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Today's Habits", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("$doneToday / ${activeHabits.size} (${(todayPct * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, color = FluentSuccess)
                    }
                    LinearProgressIndicator(progress = { todayPct }, modifier = Modifier.fillMaxWidth().height(8.dp), color = FluentSuccess)
                    Text("All streaks & completion rates computed strictly from real Room check-in records.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Active", "Paused", "Archived").forEach { tab ->
                    FilterChip(selected = filter == tab, onClick = { filter = tab }, label = { Text(tab) })
                }
            }
            Spacer(Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 80.dp),
            ) {
                if (visibleHabits.isEmpty()) {
                    item { Text("No $filter habits yet. Tap + to create a habit.", style = MaterialTheme.typography.bodySmall) }
                }
                items(visibleHabits, key = { it.id }) { habit ->
                    val dates = checkinMap[habit.id].orEmpty()
                    val (curStreak, bestStreak) = computeStreaks(dates, dateFmt)
                    val weekDone = last7Days.count { (iso, _) -> dates.contains(iso) }
                    val weekPct = (weekDone * 100) / 7
                    val color = Color(habit.colorHex)

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground),
                        border = BorderStroke(1.dp, acrylic.panelBorder),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(habit.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${habit.category} • Weekly: $weekPct% ($weekDone/7)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Streak", tint = FluentAmber, modifier = Modifier.size(16.dp))
                                Text(" $curStreak (best $bestStreak)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                last7Days.forEach { (iso, label) ->
                                    val done = dates.contains(iso)
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(if (done) color else MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable { onToggleCheckin(habit.id, iso, !done) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (done) Icon(Icons.Rounded.Check, contentDescription = "Done $iso", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(onClick = { onUpsertHabit(habit.copy(isPaused = !habit.isPaused)) }) {
                                    Icon(if (habit.isPaused) Icons.Rounded.PlayCircle else Icons.Rounded.PauseCircle, contentDescription = "Pause or resume habit")
                                }
                                IconButton(onClick = { onUpsertHabit(habit.copy(isArchived = !habit.isArchived)) }) {
                                    Icon(Icons.Rounded.Archive, contentDescription = "Archive habit")
                                }
                                IconButton(onClick = { onDeleteHabit(habit.id); onToast("Habit deleted") }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete habit", tint = FluentDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        val palette = listOf(0xFF3B82F6L, 0xFF10B981L, 0xFFF59E0BL, 0xFFEC4899L, 0xFF8B5CF6L, 0xFFEF4444L)
        var name by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Health") }
        var colorHex by remember { mutableStateOf(palette.first()) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Habit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Habit name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("habit_name_input"))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Health", "Study", "Work", "Personal", "Fitness").forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        palette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .clickable { colorHex = hex },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (colorHex == hex) Icon(Icons.Rounded.Check, contentDescription = "Selected color", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onUpsertHabit(HabitEntity(id = UUID.randomUUID().toString(), name = name.trim(), category = cat, colorHex = colorHex))
                        showCreate = false
                        onToast("Habit created")
                    }
                }, modifier = Modifier.testTag("habit_save_btn")) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }
}

private fun computeStreaks(dates: Set<String>, fmt: SimpleDateFormat): Pair<Int, Int> {
    if (dates.isEmpty()) return 0 to 0
    val cal = Calendar.getInstance()
    var current = 0
    while (true) {
        val iso = fmt.format(cal.time)
        if (dates.contains(iso)) {
            current++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        } else {
            if (current == 0) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                if (dates.contains(fmt.format(cal.time))) {
                    current++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                    continue
                }
            }
            break
        }
    }
    val sorted = dates.sorted()
    var best = 1
    var run = 1
    for (i in 1 until sorted.size) {
        val prev = runCatching { fmt.parse(sorted[i - 1])?.time }.getOrNull() ?: continue
        val curr = runCatching { fmt.parse(sorted[i])?.time }.getOrNull() ?: continue
        val diffDays = ((curr - prev) / (24L * 60L * 60L * 1000L)).toInt()
        if (diffDays == 1) {
            run++
            if (run > best) best = run
        } else if (diffDays > 1) run = 1
    }
    return current to best
}
