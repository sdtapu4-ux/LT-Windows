package com.example.commandcenter

import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.launcher.AppRepository
import com.example.launcher.DeviceHardwareSummary
import com.example.launcher.LiveSystemStatus
import com.example.launcher.SystemStatusHelper
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentBlueDarkPrimary
import com.example.ui.theme.FluentPurple
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.FluentTeal
import com.example.ui.theme.LocalAcrylicColors
import com.example.windowmanager.WindowType
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CommandCenterApp(
    activeWorkspaceName: String,
    use24HourClock: Boolean,
    openWindowCount: Int,
    onOpenWindow: (WindowType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val acrylic = LocalAcrylicColors.current
    val statusHelper = remember(context) { SystemStatusHelper(context) }
    val appRepo = remember(context) { AppRepository(context) }

    var status by remember { mutableStateOf(statusHelper.readStatus()) }
    var hardware by remember { mutableStateOf(statusHelper.readHardwareSummary()) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            status = statusHelper.readStatus()
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val timeFmt = remember(use24HourClock) {
        SimpleDateFormat(if (use24HourClock) "HH:mm" else "h:mm a", Locale.getDefault())
    }
    val dateFmt = remember { SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, acrylic.panelBorder),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FluentBlueDarkPrimary.copy(alpha = 0.2f),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Dashboard,
                            contentDescription = "Command Center",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(11.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = timeFmt.format(Date(nowMillis)),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = dateFmt.format(Date(nowMillis)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Workspace: $activeWorkspaceName • Ultimate Experience 2.0",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = {
                            status = statusHelper.readStatus()
                            hardware = statusHelper.readHardwareSummary()
                            nowMillis = System.currentTimeMillis()
                        },
                        modifier = Modifier.testTag("command_center_refresh_btn"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh status")
                    }
                }
            }
        }

        item {
            Text("Live System Status", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            StatusGrid(status = status, hardware = hardware, openWindowCount = openWindowCount)
        }

        item {
            ResourceBarsCard(hardware = hardware)
        }

        item {
            Text("Android Quick Settings", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            val quickSettings = listOf(
                Triple("Wi-Fi", Icons.Rounded.Wifi, Settings.ACTION_WIFI_SETTINGS),
                Triple("Bluetooth", Icons.Rounded.Bluetooth, Settings.ACTION_BLUETOOTH_SETTINGS),
                Triple("Display", Icons.Rounded.Brightness6, Settings.ACTION_DISPLAY_SETTINGS),
                Triple("Battery", Icons.Rounded.BatteryStd, Settings.ACTION_BATTERY_SAVER_SETTINGS),
                Triple("Sound", Icons.Rounded.VolumeUp, Settings.ACTION_SOUND_SETTINGS),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickSettings.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (label, icon, action) ->
                            OutlinedButton(
                                onClick = { appRepo.openAndroidSettings(action) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("command_settings_${label.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Text("Launcher Quick Actions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            val actions = listOf(
                Triple("Theme Studio", Icons.Rounded.Palette, WindowType.THEME_STUDIO),
                Triple("File Explorer", Icons.Rounded.Folder, WindowType.FILE_EXPLORER),
                Triple("Task Manager", Icons.Rounded.Speed, WindowType.TASK_MANAGER),
                Triple("Focus Mode", Icons.Rounded.DoNotDisturbOn, WindowType.FOCUS_MODE),
                Triple("Workspaces", Icons.Rounded.Workspaces, WindowType.WORKSPACE_MANAGER),
                Triple("Diagnostics", Icons.Rounded.PhoneAndroid, WindowType.SYSTEM_DIAGNOSTICS),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                actions.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (label, icon, type) ->
                            FilledTonalButton(
                                onClick = { onOpenWindow(type) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("command_open_${type.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground),
                border = BorderStroke(1.dp, acrylic.panelBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Device Identity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Model: ${hardware.manufacturer} ${hardware.model}", style = MaterialTheme.typography.bodySmall)
                    Text("Android: ${hardware.androidVersion} (API ${hardware.apiLevel}) • ${hardware.cpuAbi}", style = MaterialTheme.typography.bodySmall)
                    Text("Display: ${hardware.screenResolution} @ ${hardware.screenDensityDpi} dpi", style = MaterialTheme.typography.bodySmall)
                    Text("Security Patch: ${Build.VERSION.SECURITY_PATCH}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Developer: LT Tapu Sutradhar • Zero-cost offline launcher", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun StatusGrid(
    status: LiveSystemStatus,
    hardware: DeviceHardwareSummary,
    openWindowCount: Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusTile(
                icon = Icons.Rounded.Wifi,
                label = "Wi-Fi",
                value = if (status.isWifiConnected) "Connected" else if (status.isNetworkAvailable) "Other Net" else "Offline",
                tint = if (status.isWifiConnected) FluentSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            StatusTile(
                icon = Icons.Rounded.Bluetooth,
                label = "Bluetooth",
                value = if (status.isBluetoothEnabled) "Enabled" else "Off",
                tint = if (status.isBluetoothEnabled) FluentBlueDarkPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusTile(
                icon = if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                label = "Battery",
                value = "${status.batteryPercent}% ${if (status.isCharging) "(Charging)" else "(${status.batteryHealth})"}",
                tint = if (status.batteryPercent <= 20 && !status.isCharging) FluentAmber else FluentSuccess,
                modifier = Modifier.weight(1f),
            )
            StatusTile(
                icon = Icons.Rounded.Dashboard,
                label = "Windows",
                value = "$openWindowCount open • ${hardware.cpuAbi}",
                tint = FluentPurple,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatusTile(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = acrylic.panelBackground,
        border = BorderStroke(1.dp, acrylic.panelBorder),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ResourceBarsCard(hardware: DeviceHardwareSummary) {
    val acrylic = LocalAcrylicColors.current
    val usedRamMb = (hardware.totalRamMb - hardware.availableRamMb).coerceAtLeast(0L)
    val ramProgress = if (hardware.totalRamMb > 0L) (usedRamMb.toFloat() / hardware.totalRamMb.toFloat()).coerceIn(0f, 1f) else 0f
    val usedStorageGb = (hardware.totalStorageGb - hardware.freeStorageGb).coerceAtLeast(0f)
    val storageProgress = if (hardware.totalStorageGb > 0f) (usedStorageGb / hardware.totalStorageGb).coerceIn(0f, 1f) else 0f

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground),
        border = BorderStroke(1.dp, acrylic.panelBorder),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Memory, contentDescription = "RAM", tint = FluentTeal, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "RAM: $usedRamMb MB / ${hardware.totalRamMb} MB (${hardware.availableRamMb} MB free)",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
            }
            LinearProgressIndicator(
                progress = { ramProgress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = FluentTeal,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Storage, contentDescription = "Storage", tint = FluentAmber, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "Storage: %.1f GB / %.1f GB (%.1f GB free)".format(usedStorageGb, hardware.totalStorageGb, hardware.freeStorageGb),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
            }
            LinearProgressIndicator(
                progress = { storageProgress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = FluentAmber,
            )
        }
    }
}
