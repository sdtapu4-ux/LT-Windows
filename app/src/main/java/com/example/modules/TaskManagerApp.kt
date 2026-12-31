package com.example.modules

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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.commonui.BuiltInAppBadge
import com.example.commonui.SettingsSectionCard
import com.example.launcher.DeviceHardwareSummary
import com.example.launcher.LiveSystemStatus
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.windowmanager.DesktopWindow
import kotlinx.coroutines.delay

@Composable
fun TaskManagerApp(
    openWindows: List<DesktopWindow>,
    virtualDesktopNames: List<String>,
    systemStatus: LiveSystemStatus,
    readHardware: () -> DeviceHardwareSummary,
    onRefreshSystem: () -> Unit,
    onFocusWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
) {
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000L)
            onRefreshSystem()
            tick++
        }
    }

    val hardware = remember(tick) { readHardware() }
    val runtime = Runtime.getRuntime()
    val heapUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)
    val heapMaxMb = (runtime.maxMemory() / (1024L * 1024L)).coerceAtLeast(1L)
    val usedRamMb = (hardware.totalRamMb - hardware.availableRamMb).coerceAtLeast(0L)
    val ramRatio = if (hardware.totalRamMb > 0L) usedRamMb.toFloat() / hardware.totalRamMb.toFloat() else 0f
    val usedStorageGb = (hardware.totalStorageGb - hardware.freeStorageGb).coerceAtLeast(0f)
    val storageRatio = if (hardware.totalStorageGb > 0f) usedStorageGb / hardware.totalStorageGb else 0f
    val cpuCores = Runtime.getRuntime().availableProcessors()

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("task_manager_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Memory, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Live System Monitor", style = MaterialTheme.typography.titleMedium)
                }
                IconButton(onClick = { onRefreshSystem(); tick++ }) {
                    Icon(Icons.Rounded.Refresh, "Refresh metrics")
                }
            }
        }

        item {
            SettingsSectionCard(title = "Device Memory (RAM)") {
                Text(
                    "$usedRamMb MB / ${hardware.totalRamMb} MB (${(ramRatio * 100).toInt()}%)",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = { ramRatio.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Text(
                    "Launcher JVM Heap: $heapUsedMb MB / $heapMaxMb MB",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SettingsSectionCard(title = "Internal Storage & CPU") {
                Text(
                    "Storage: %.1f GB / %.1f GB (%.1f GB free)".format(usedStorageGb, hardware.totalStorageGb, hardware.freeStorageGb),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = { storageRatio.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(
                    "CPU: ${hardware.cpuAbi} • $cpuCores cores • Battery: ${systemStatus.batteryPercent}% (${systemStatus.batteryHealth}, %.1f °C)".format(systemStatus.batteryTempCelsius),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Text(
                "Running Launcher Windows (${openWindows.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (openWindows.isEmpty()) {
            item {
                Text("No built-in windows running.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(openWindows, key = { it.id }) { win ->
                val deskLabel = virtualDesktopNames.getOrElse(win.desktopIndex) { "Desktop ${win.desktopIndex + 1}" }
                Surface(
                    onClick = { onFocusWindow(win.id) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BuiltInAppBadge(win.type, sizeDp = 28.dp, iconSizeDp = 16.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(win.type.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "$deskLabel • ${win.snapLayout.label}${if (win.isMinimized) " • Minimized" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onCloseWindow(win.id) }) {
                            Icon(Icons.Rounded.Close, "End task ${win.type.title}", tint = FluentDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Android restricts third-party launchers from viewing or killing other apps' private processes. This monitor displays real device hardware telemetry and launcher-managed windows.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
