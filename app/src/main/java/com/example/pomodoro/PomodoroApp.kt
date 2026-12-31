package com.example.pomodoro

import android.media.AudioManager
import android.media.ToneGenerator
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.database.PomodoroSessionEntity
import com.example.ui.theme.FluentCoral
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.LocalAcrylicColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PomodoroTimerState(
    val mode: String = "FOCUS", // FOCUS, SHORT_BREAK, LONG_BREAK
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val completedFocusCount: Int = 0,
    val startedAtMillis: Long = 0L,
)

fun playPomodoroChime() {
    runCatching {
        val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60)
        tg.startTone(ToneGenerator.TONE_PROP_ACK, 220)
        tg.release()
    }
}

@Composable
fun PomodoroApp(
    state: PomodoroTimerState,
    sessions: List<PomodoroSessionEntity>,
    focusMin: Int,
    shortMin: Int,
    longMin: Int,
    sessionsBeforeLong: Int,
    dailyGoal: Int,
    soundEnabled: Boolean,
    onSelectMode: (String) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onReset: () -> Unit,
    onSkipBreak: () -> Unit,
    onSaveConfig: (focusMin: Int, shortMin: Int, longMin: Int, beforeLong: Int, goal: Int, sound: Boolean) -> Unit,
    onClearSessions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todayFocus = sessions.count { it.mode == "FOCUS" && it.completed && it.dateIso == todayIso }
    val goalProgress = if (dailyGoal <= 0) 0f else (todayFocus.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
    val mins = state.remainingSeconds / 60
    val secs = state.remainingSeconds % 60
    val timerProgress = if (state.totalSeconds > 0) (1f - state.remainingSeconds.toFloat() / state.totalSeconds.toFloat()).coerceIn(0f, 1f) else 0f

    var cfgFocus by remember(focusMin) { mutableIntStateOf(focusMin) }
    var cfgShort by remember(shortMin) { mutableIntStateOf(shortMin) }
    var cfgLong by remember(longMin) { mutableIntStateOf(longMin) }
    var cfgGoal by remember(dailyGoal) { mutableIntStateOf(dailyGoal) }
    var cfgSound by remember(soundEnabled) { mutableStateOf(soundEnabled) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("FOCUS" to "Focus", "SHORT_BREAK" to "Short Break", "LONG_BREAK" to "Long Break").forEach { (key, label) ->
                    FilterChip(selected = state.mode == key, onClick = { onSelectMode(key) }, label = { Text(label) })
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (state.mode == "FOCUS") FluentCoral.copy(alpha = 0.14f) else FluentSuccess.copy(alpha = 0.14f),
                ),
                border = BorderStroke(1.dp, acrylic.panelBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = "Pomodoro Timer", tint = if (state.mode == "FOCUS") FluentCoral else FluentSuccess, modifier = Modifier.size(28.dp))
                    Text("%02d:%02d".format(mins, secs), fontSize = 54.sp, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = { timerProgress }, modifier = Modifier.fillMaxWidth().height(8.dp), color = if (state.mode == "FOCUS") FluentCoral else FluentSuccess)
                    Text("Session streak: ${state.completedFocusCount} • Goal: $todayFocus / $dailyGoal today", style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(progress = { goalProgress }, modifier = Modifier.fillMaxWidth().height(6.dp), color = FluentSuccess)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!state.isRunning) {
                            Button(onClick = onStart, modifier = Modifier.height(48.dp).testTag("pomodoro_start_btn"), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Start")
                                Spacer(Modifier.width(4.dp))
                                Text("Start")
                            }
                        } else if (state.isPaused) {
                            Button(onClick = onResume, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume")
                                Spacer(Modifier.width(4.dp))
                                Text("Resume")
                            }
                        } else {
                            Button(onClick = onPause, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause")
                                Spacer(Modifier.width(4.dp))
                                Text("Pause")
                            }
                        }
                        if (state.isRunning) {
                            OutlinedButton(onClick = onStop, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Stop")
                            }
                        }
                        OutlinedButton(onClick = onReset, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
                        }
                        if (state.mode != "FOCUS") {
                            OutlinedButton(onClick = onSkipBreak, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Skip break")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Configuration", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Focus: $cfgFocus min", style = MaterialTheme.typography.labelMedium)
                    Slider(value = cfgFocus.toFloat(), onValueChange = { cfgFocus = it.toInt() }, onValueChangeFinished = { onSaveConfig(cfgFocus, cfgShort, cfgLong, sessionsBeforeLong, cfgGoal, cfgSound) }, valueRange = 5f..90f)
                    Text("Short break: $cfgShort min", style = MaterialTheme.typography.labelMedium)
                    Slider(value = cfgShort.toFloat(), onValueChange = { cfgShort = it.toInt() }, onValueChangeFinished = { onSaveConfig(cfgFocus, cfgShort, cfgLong, sessionsBeforeLong, cfgGoal, cfgSound) }, valueRange = 1f..30f)
                    Text("Long break: $cfgLong min", style = MaterialTheme.typography.labelMedium)
                    Slider(value = cfgLong.toFloat(), onValueChange = { cfgLong = it.toInt() }, onValueChangeFinished = { onSaveConfig(cfgFocus, cfgShort, cfgLong, sessionsBeforeLong, cfgGoal, cfgSound) }, valueRange = 5f..45f)
                    Text("Daily focus goal: $cfgGoal sessions", style = MaterialTheme.typography.labelMedium)
                    Slider(value = cfgGoal.toFloat(), onValueChange = { cfgGoal = it.toInt() }, onValueChangeFinished = { onSaveConfig(cfgFocus, cfgShort, cfgLong, sessionsBeforeLong, cfgGoal, cfgSound) }, valueRange = 1f..16f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Completion sound cue", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Switch(checked = cfgSound, onCheckedChange = {
                            cfgSound = it
                            onSaveConfig(cfgFocus, cfgShort, cfgLong, sessionsBeforeLong, cfgGoal, it)
                        })
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Session History (${sessions.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (sessions.isNotEmpty()) {
                    IconButton(onClick = onClearSessions) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear history", tint = FluentDanger)
                    }
                }
            }
        }
        items(sessions.take(20), key = { it.id }) { s ->
            Surface(shape = RoundedCornerShape(10.dp), color = acrylic.panelBackground, border = BorderStroke(1.dp, acrylic.panelBorder), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.mode.replace("_", " "), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("${s.durationMinutes} min • ${s.dateIso} • ${if (s.completed) "Done" else "Stopped"}", style = MaterialTheme.typography.labelSmall, color = if (s.completed) FluentSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
