package com.example.quicksettings

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.commonui.AcrylicPanel
import com.example.datastore.ThemeMode
import com.example.launcher.AppRepository
import com.example.launcher.LiveSystemStatus
import com.example.ui.theme.LocalAcrylicColors

@Composable
fun QuickSettingsOverlay(
    visible: Boolean,
    animationsEnabled: Boolean,
    systemStatus: LiveSystemStatus,
    themeMode: ThemeMode,
    appRepository: AppRepository,
    onDismiss: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
    onOpenDefaultHomeSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current

    AnimatedVisibility(
        visible = visible,
        enter = if (animationsEnabled) fadeIn() + slideInVertically { it / 5 } else fadeIn(),
        exit = if (animationsEnabled) fadeOut() + slideOutVertically { it / 5 } else fadeOut(),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.2f))
                .clickable(interactionSource = null, indication = null) { onDismiss() }
                .padding(12.dp),
            contentAlignment = Alignment.BottomEnd,
        ) {
            AcrylicPanel(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .clickable(interactionSource = null, indication = null) { }
                    .testTag("quick_settings_panel"),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Quick Settings",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Restricted Android controls open system settings directly",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))

                    // Row 1 of quick tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickToggleTile(
                            icon = if (systemStatus.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            label = "Wi-Fi",
                            status = if (systemStatus.isWifiConnected) "Connected" else "Open settings",
                            active = systemStatus.isWifiConnected,
                            onClick = { appRepository.openAndroidSettings(Settings.ACTION_WIFI_SETTINGS) },
                            modifier = Modifier.weight(1f),
                        )
                        QuickToggleTile(
                            icon = if (systemStatus.isBluetoothEnabled) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
                            label = "Bluetooth",
                            status = if (systemStatus.isBluetoothEnabled) "On" else "Off / Settings",
                            active = systemStatus.isBluetoothEnabled,
                            onClick = { appRepository.openAndroidSettings(Settings.ACTION_BLUETOOTH_SETTINGS) },
                            modifier = Modifier.weight(1f),
                        )
                        QuickToggleTile(
                            icon = Icons.Rounded.AirplanemodeActive,
                            label = "Airplane",
                            status = if (systemStatus.isAirplaneModeOn) "On" else "Off",
                            active = systemStatus.isAirplaneModeOn,
                            onClick = { appRepository.openAndroidSettings(Settings.ACTION_AIRPLANE_MODE_SETTINGS) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Row 2 of quick tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickToggleTile(
                            icon = if (themeMode == ThemeMode.LIGHT) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            label = "Theme",
                            status = when (themeMode) {
                                ThemeMode.DARK -> "Dark"
                                ThemeMode.LIGHT -> "Light"
                                ThemeMode.SYSTEM -> "System"
                            },
                            active = themeMode == ThemeMode.DARK,
                            onClick = onToggleTheme,
                            modifier = Modifier.weight(1f),
                        )
                        QuickToggleTile(
                            icon = Icons.Rounded.Home,
                            label = "Default Home",
                            status = "Switch launcher",
                            active = false,
                            onClick = {
                                onDismiss()
                                onOpenDefaultHomeSettings()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Brightness slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BrightnessHigh,
                            contentDescription = "Brightness",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Slider(
                            value = systemStatus.screenBrightness.toFloat(),
                            onValueChange = { onBrightnessChange(it.toInt()) },
                            valueRange = 10f..255f,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${(systemStatus.screenBrightness * 100 / 255)}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(36.dp),
                        )
                    }

                    // Media volume slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Media Volume",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Slider(
                            value = systemStatus.mediaVolume.toFloat(),
                            onValueChange = { onVolumeChange(it.toInt()) },
                            valueRange = 0f..systemStatus.maxMediaVolume.toFloat(),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${(systemStatus.mediaVolume * 100 / systemStatus.maxMediaVolume)}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(36.dp),
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(6.dp))

                    // Battery & Launcher Settings footer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (systemStatus.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                contentDescription = "Battery",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${systemStatus.batteryPercent}%${if (systemStatus.isCharging) " • Charging" else ""} • ${systemStatus.batteryHealth}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(onClick = {
                            onDismiss()
                            onOpenLauncherSettings()
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Open Launcher Settings",
                                tint = acrylic.isDark.let { MaterialTheme.colorScheme.onSurface },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToggleTile(
    icon: ImageVector,
    label: String,
    status: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            color = if (active) MaterialTheme.colorScheme.primary else acrylic.cardBackground,
            border = BorderStroke(1.dp, if (active) Color.Transparent else MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
