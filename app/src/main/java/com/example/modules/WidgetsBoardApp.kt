package com.example.modules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.commonui.BuiltInAppBadge
import com.example.commonui.SettingsSectionCard
import com.example.datastore.CalendarEventItem
import com.example.datastore.NoteItem
import com.example.launcher.DeviceHardwareSummary
import com.example.launcher.LiveSystemStatus
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.windowmanager.WindowType
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WidgetsBoardApp(
    use24HourClock: Boolean,
    systemStatus: LiveSystemStatus,
    readHardware: () -> DeviceHardwareSummary,
    calendarEvents: List<CalendarEventItem>,
    notes: List<NoteItem>,
    onSaveQuickNote: (NoteItem) -> Unit,
    onOpenWindow: (WindowType) -> Unit,
    onSearchWeb: (String) -> Unit,
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var searchInput by remember { mutableStateOf("") }
    var quickNoteText by remember(notes) {
        mutableStateOf(notes.firstOrNull { it.id == "widget_quick_note" }?.content.orEmpty())
    }
    val hardware = remember { readHardware() }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val usedRamMb = (hardware.totalRamMb - hardware.availableRamMb).coerceAtLeast(0L)
    val ramRatio = if (hardware.totalRamMb > 0L) usedRamMb.toFloat() / hardware.totalRamMb.toFloat() else 0f
    val timeFmt = if (use24HourClock) "HH:mm:ss" else "h:mm:ss a"

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("widgets_board_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchInput,
                    onValueChange = { searchInput = it },
                    placeholder = { Text("Search the web in LT Browser...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = {
                    if (searchInput.isNotBlank()) {
                        onSearchWeb(searchInput.trim())
                        searchInput = ""
                    }
                }) { Text("Go") }
            }
        }

        item {
            SettingsSectionCard(title = "Clock & Date") {
                Text(
                    SimpleDateFormat(timeFmt, Locale.getDefault()).format(Date(nowMs)),
                    fontSize = 32.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date(nowMs)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SettingsSectionCard(title = "Quick Launch") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(WindowType.PAINT, WindowType.TASK_MANAGER, WindowType.QR_SCANNER, WindowType.VOICE_RECORDER).forEach { wt ->
                        FilterChip(
                            selected = false,
                            onClick = { onOpenWindow(wt) },
                            leadingIcon = { BuiltInAppBadge(wt, sizeDp = 20.dp, iconSizeDp = 12.dp) },
                            label = { Text(wt.title.removePrefix("LT "), maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Device Health") {
                Text(
                    "RAM: $usedRamMb / ${hardware.totalRamMb} MB • Battery: ${systemStatus.batteryPercent}%${if (systemStatus.isCharging) " (Charging)" else ""}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = { ramRatio.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Text(
                    "Free Storage: %.1f GB / %.1f GB".format(hardware.freeStorageGb, hardware.totalStorageGb),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SettingsSectionCard(title = "Calendar Reminders (${calendarEvents.size})") {
                val upcoming = calendarEvents.sortedBy { it.dateIso }.take(4)
                if (upcoming.isEmpty()) {
                    Text("No reminders yet. Add one in LT Calendar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    upcoming.forEach { ev ->
                        Text("• ${ev.dateIso} — ${ev.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Button(onClick = { onOpenWindow(WindowType.CALENDAR) }) { Text("Open LT Calendar") }
            }
        }

        item {
            SettingsSectionCard(title = "Quick Note") {
                OutlinedTextField(
                    value = quickNoteText,
                    onValueChange = { quickNoteText = it },
                    placeholder = { Text("Jot down a quick thought...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        onSaveQuickNote(
                            NoteItem(
                                id = "widget_quick_note",
                                title = "Widgets Quick Note",
                                content = quickNoteText,
                                updatedAtMillis = System.currentTimeMillis(),
                            )
                        )
                    }) { Text("Save Note") }
                    Spacer(Modifier.width(4.dp))
                }
            }
        }
    }
}
