package com.example.builtinapps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.datastore.CalendarEventItem
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ClockApp(use24HourClock: Boolean) {
    var tab by remember { mutableStateOf("Clock") }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Stopwatch
    var swRunning by remember { mutableStateOf(false) }
    var swElapsedMs by remember { mutableLongStateOf(0L) }
    var laps by remember { mutableStateOf<List<String>>(emptyList()) }

    // Timer
    var timerSecondsLeft by remember { mutableIntStateOf(60) }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(swRunning) {
        while (swRunning) {
            delay(100L)
            swElapsedMs += 100L
        }
    }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSecondsLeft > 0) {
            delay(1000L)
            timerSecondsLeft -= 1
            if (timerSecondsLeft == 0) timerRunning = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
            .testTag("clock_app"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Clock", "Stopwatch", "Timer").forEach { item ->
                FilterChip(
                    selected = tab == item,
                    onClick = { tab = item },
                    label = { Text(item) },
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        when (tab) {
            "Clock" -> {
                val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
                val primaryColor = MaterialTheme.colorScheme.primary
                val onSurface = MaterialTheme.colorScheme.onSurface
                val outline = MaterialTheme.colorScheme.outline

                Canvas(modifier = Modifier.size(164.dp)) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(color = outline, radius = radius, style = Stroke(width = 6f))
                    for (i in 0 until 12) {
                        val angle = Math.toRadians((i * 30 - 90).toDouble())
                        val start = Offset(
                            center.x + (radius * 0.80f) * cos(angle).toFloat(),
                            center.y + (radius * 0.80f) * sin(angle).toFloat(),
                        )
                        val end = Offset(
                            center.x + (radius * 0.92f) * cos(angle).toFloat(),
                            center.y + (radius * 0.92f) * sin(angle).toFloat(),
                        )
                        drawLine(onSurface.copy(alpha = 0.65f), start, end, strokeWidth = if (i % 3 == 0) 5f else 2.5f)
                    }
                    val secAngle = Math.toRadians((cal.get(Calendar.SECOND) * 6 - 90).toDouble())
                    val minAngle = Math.toRadians((cal.get(Calendar.MINUTE) * 6 - 90).toDouble())
                    val hrAngle = Math.toRadians(((cal.get(Calendar.HOUR) * 30 + cal.get(Calendar.MINUTE) * 0.5) - 90))
                    drawLine(onSurface, center, Offset(center.x + radius * 0.45f * cos(hrAngle).toFloat(), center.y + radius * 0.45f * sin(hrAngle).toFloat()), 9f, StrokeCap.Round)
                    drawLine(onSurface, center, Offset(center.x + radius * 0.68f * cos(minAngle).toFloat(), center.y + radius * 0.68f * sin(minAngle).toFloat()), 6f, StrokeCap.Round)
                    drawLine(primaryColor, center, Offset(center.x + radius * 0.78f * cos(secAngle).toFloat(), center.y + radius * 0.78f * sin(secAngle).toFloat()), 3f, StrokeCap.Round)
                    drawCircle(primaryColor, radius = 8f, center = center)
                }
                Spacer(Modifier.height(14.dp))
                val fmt = if (use24HourClock) "HH:mm:ss" else "h:mm:ss a"
                Text(
                    text = SimpleDateFormat(fmt, Locale.getDefault()).format(Date(nowMs)),
                    fontSize = 30.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date(nowMs)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            "Stopwatch" -> {
                val formatted = formatStopwatch(swElapsedMs)
                Text(
                    text = formatted,
                    fontSize = 34.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { swRunning = !swRunning }) {
                        Icon(if (swRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (swRunning) "Pause" else "Start")
                    }
                    OutlinedButton(onClick = {
                        if (swElapsedMs > 0L) laps = listOf("#${laps.size + 1}  $formatted") + laps
                    }) {
                        Icon(Icons.Rounded.Flag, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Lap")
                    }
                    IconButton(onClick = { swRunning = false; swElapsedMs = 0L; laps = emptyList() }) {
                        Icon(Icons.Rounded.Refresh, "Reset stopwatch")
                    }
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    items(laps) { lap ->
                        Text(
                            text = lap,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp),
                        )
                    }
                }
            }

            "Timer" -> {
                val mins = timerSecondsLeft / 60
                val secs = timerSecondsLeft % 60
                Text(
                    text = "%02d:%02d".format(mins, secs),
                    fontSize = 40.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30 to "30s", 60 to "1m", 300 to "5m", 600 to "10m").forEach { (sec, label) ->
                        FilterChip(
                            selected = false,
                            onClick = { timerRunning = false; timerSecondsLeft = sec },
                            label = { Text(label) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { if (timerSecondsLeft > 0) timerRunning = !timerRunning }) {
                        Icon(if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (timerRunning) "Pause" else "Start")
                    }
                    OutlinedButton(onClick = { timerRunning = false; timerSecondsLeft = 60 }) {
                        Text("Reset")
                    }
                }
            }
        }
    }
}

private fun formatStopwatch(ms: Long): String {
    val totalSec = ms / 1000
    val mins = totalSec / 60
    val secs = totalSec % 60
    val tenths = (ms % 1000) / 100
    return "%02d:%02d.%d".format(mins, secs, tenths)
}

@Composable
fun CalendarApp(
    events: List<CalendarEventItem>,
    onAddEvent: (String, String) -> Unit,
    onDeleteEvent: (String) -> Unit,
) {
    var monthOffset by remember { mutableIntStateOf(0) }
    val todayCal = remember { Calendar.getInstance() }
    val isoFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    var selectedDateIso by remember { mutableStateOf(isoFormat.format(Date())) }
    var newEventTitle by remember { mutableStateOf("") }

    val cal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = remember(cal) { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time) }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - 1
    val dayEvents = remember(events, selectedDateIso) { events.filter { it.dateIso == selectedDateIso } }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp).testTag("calendar_app")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(monthTitle, style = MaterialTheme.typography.titleLarge)
            Row {
                IconButton(onClick = { monthOffset -= 1 }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month") }
                IconButton(onClick = { monthOffset += 1 }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month") }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
                Text(
                    d,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7
        for (row in 0 until (totalCells / 7)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val dayNum = row * 7 + col - firstDayOffset + 1
                    val isValid = dayNum in 1..daysInMonth
                    val dateIso = if (isValid) {
                        val c = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, dayNum) }
                        isoFormat.format(c.time)
                    } else ""
                    val isSelected = isValid && dateIso == selectedDateIso
                    val isToday = isValid &&
                        cal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                        cal.get(Calendar.MONTH) == todayCal.get(Calendar.MONTH) &&
                        dayNum == todayCal.get(Calendar.DAY_OF_MONTH)
                    val hasEvent = isValid && events.any { it.dateIso == dateIso }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.2f)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                    else -> Color.Transparent
                                }
                            )
                            .clickable(enabled = isValid) { selectedDateIso = dateIso },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isValid) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    dayNum.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                if (hasEvent) {
                                    Box(
                                        Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Reminders for $selectedDateIso", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = newEventTitle,
                onValueChange = { newEventTitle = it },
                placeholder = { Text("Add quick reminder...") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = {
                if (newEventTitle.isNotBlank()) {
                    onAddEvent(selectedDateIso, newEventTitle)
                    newEventTitle = ""
                }
            }) {
                Icon(Icons.Rounded.Add, null)
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(dayEvents, key = { it.id }) { ev ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(ev.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteEvent(ev.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete reminder", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
