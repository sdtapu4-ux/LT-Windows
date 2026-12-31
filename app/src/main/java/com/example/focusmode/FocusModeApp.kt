package com.example.focusmode

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.commonui.SettingsSectionCard
import com.example.database.FocusSessionEntity
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FocusTimerState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val targetMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val startedAtMillis: Long = 0L,
)

@Composable
fun FocusModeApp(
    timerState: FocusTimerState,
    hideWidgets: Boolean,
    hideSuggestions: Boolean,
    sessions: List<FocusSessionEntity>,
    onStart: (Int) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onSetPreferences: (hideWidgets: Boolean, hideSuggestions: Boolean) -> Unit,
    onClearSessions: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var durationSlider by remember { mutableFloatStateOf(timerState.targetMinutes.toFloat()) }
    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
        onToast(if (granted) "Focus completion notifications enabled" else "Notifications denied; in-app alerts still work")
    }

    val mins = timerState.remainingSeconds / 60
    val secs = timerState.remainingSeconds % 60
    val formatted = "%02d:%02d".format(mins, secs)
    val progress = if (timerState.totalSeconds > 0 && timerState.isActive) {
        1f - (timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat())
    } else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("focus_mode_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionCard(title = "Focus Timer") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (timerState.isActive) formatted else "%02d:00".format(durationSlider.toInt()),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Light,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = if (timerState.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    if (timerState.isActive) {
                        LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(15, 25, 45, 60).forEach { m ->
                            FilterChip(
                                selected = durationSlider.toInt() == m,
                                onClick = { if (!timerState.isActive) durationSlider = m.toFloat() },
                                label = { Text("${m}m") },
                            )
                        }
                    }
                    if (!timerState.isActive) {
                        Slider(
                            value = durationSlider,
                            onValueChange = { durationSlider = it },
                            valueRange = 5f..120f,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!timerState.isActive) {
                            Button(onClick = { onStart(durationSlider.toInt()) }, modifier = Modifier.testTag("focus_start_button")) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Start Focus")
                            }
                        } else {
                            if (timerState.isPaused) {
                                Button(onClick = onResume) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Resume")
                                }
                            } else {
                                Button(onClick = onPause) {
                                    Icon(Icons.Rounded.Pause, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pause")
                                }
                            }
                            OutlinedButton(onClick = onStop) {
                                Icon(Icons.Rounded.Stop, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("End")
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Distraction-Free Desktop Options") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hide Desktop Clock & Sticky Notes", style = MaterialTheme.typography.bodyMedium)
                        Text("Clears desktop widgets while a Focus session is active.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = hideWidgets, onCheckedChange = { onSetPreferences(it, hideSuggestions) })
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hide Smart Suggestions", style = MaterialTheme.typography.bodyMedium)
                        Text("Keeps recommendations quiet during focus blocks.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = hideSuggestions, onCheckedChange = { onSetPreferences(hideWidgets, it) })
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Allow Completion Notification")
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Note: Focus Mode never silently modifies Android's system Do Not Disturb setting.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Session History (${sessions.size})", style = MaterialTheme.typography.titleSmall)
                if (sessions.isNotEmpty()) {
                    OutlinedButton(onClick = onClearSessions) { Text("Clear") }
                }
            }
        }
        if (sessions.isEmpty()) {
            item {
                Text("Completed and ended focus sessions are stored locally in Room.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(sessions, key = { it.id }) { s ->
                val dateStr = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(s.startedAtMillis))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("${s.durationMinutes} min Focus Session", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            if (s.completed) "Completed" else "Ended early",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (s.completed) FluentSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
