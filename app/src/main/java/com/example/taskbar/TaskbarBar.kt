package com.example.taskbar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.sp
import com.example.commonui.BuiltInAppBadge
import com.example.commonui.OriginalStartEmblem
import com.example.datastore.LauncherSettings
import com.example.datastore.TaskbarAlignment
import com.example.launcher.LiveSystemStatus
import com.example.ui.theme.LocalAcrylicColors
import com.example.windowmanager.DesktopWindow
import com.example.windowmanager.WindowType
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TaskbarBar(
    settings: LauncherSettings,
    systemStatus: LiveSystemStatus,
    openWindows: List<DesktopWindow>,
    focusedWindowId: String?,
    isStartMenuOpen: Boolean,
    isTaskViewOpen: Boolean,
    isQuickSettingsOpen: Boolean,
    isNotificationCenterOpen: Boolean,
    isAutoRevealActive: Boolean,
    onRevealAutoHidden: () -> Unit,
    onStartClick: () -> Unit,
    onSearchClick: () -> Unit,
    onTaskViewClick: () -> Unit,
    onWindowIconClick: (WindowType) -> Unit,
    onBrowserClick: () -> Unit,
    onQuickSettingsClick: () -> Unit,
    onClockClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current
    val shouldShow = settings.taskbarVisible && (!settings.taskbarAutoHide || isAutoRevealActive || isStartMenuOpen || isQuickSettingsOpen || isNotificationCenterOpen)

    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }
    val timeText = remember(now, settings.use24HourClock) {
        val pattern = if (settings.use24HourClock) "HH:mm" else "h:mm a"
        SimpleDateFormat(pattern, Locale.getDefault()).format(now)
    }
    val dateShort = remember(now) {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(now)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Slim touch handle when taskbar is auto-hidden or hidden
        if (!shouldShow && settings.taskbarVisible) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clickable { onRevealAutoHidden() }
                    .testTag("taskbar_reveal_handle"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(92.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.55f)),
                )
            }
        }

        AnimatedVisibility(
            visible = shouldShow,
            enter = if (settings.animationsEnabled) slideInVertically { it } + fadeIn() else fadeIn(),
            exit = if (settings.animationsEnabled) slideOutVertically { it } + fadeOut() else fadeOut(),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("windows_taskbar"),
                color = acrylic.taskbarBackground,
                border = BorderStroke(1.dp, acrylic.panelBorder),
                shadowElevation = 14.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val primaryIconsArrangement = if (settings.taskbarAlignment == TaskbarAlignment.CENTER) {
                        Arrangement.Center
                    } else {
                        Arrangement.Start
                    }

                    // Main Pinned & Running Icons
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = primaryIconsArrangement,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TaskbarIconButton(
                            active = isStartMenuOpen,
                            isRunning = isStartMenuOpen,
                            onClick = onStartClick,
                            testTag = "taskbar_start_button",
                        ) {
                            OriginalStartEmblem(sizeDp = 24.dp)
                        }
                        TaskbarIconButton(
                            active = false,
                            isRunning = false,
                            onClick = onSearchClick,
                            testTag = "taskbar_search_button",
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search apps",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        TaskbarIconButton(
                            active = isTaskViewOpen,
                            isRunning = openWindows.isNotEmpty(),
                            onClick = onTaskViewClick,
                            testTag = "taskbar_taskview_button",
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = "Task View",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp),
                            )
                        }

                        // Pinned built-in shortcuts
                        val pinnedBarTypes = listOf(
                            WindowType.FILE_EXPLORER,
                            WindowType.SETTINGS,
                        )
                        pinnedBarTypes.forEach { type ->
                            val win = openWindows.firstOrNull { it.type == type }
                            TaskbarIconButton(
                                active = win != null && win.id == focusedWindowId && !win.isMinimized,
                                isRunning = win != null,
                                onClick = { onWindowIconClick(type) },
                                testTag = "taskbar_${type.name.lowercase()}",
                            ) {
                                BuiltInAppBadge(type, sizeDp = 26.dp, iconSizeDp = 16.dp)
                            }
                        }

                        // Browser shortcut
                        TaskbarIconButton(
                            active = false,
                            isRunning = false,
                            onClick = onBrowserClick,
                            testTag = "taskbar_browser",
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = "Open Browser",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(23.dp),
                            )
                        }

                        // Additional running built-in windows
                        openWindows
                            .filter { it.type !in pinnedBarTypes }
                            .forEach { win ->
                                TaskbarIconButton(
                                    active = win.id == focusedWindowId && !win.isMinimized,
                                    isRunning = true,
                                    onClick = { onWindowIconClick(win.type) },
                                    testTag = "taskbar_running_${win.type.name.lowercase()}",
                                ) {
                                    BuiltInAppBadge(win.type, sizeDp = 26.dp, iconSizeDp = 16.dp)
                                }
                            }
                    }

                    // Right-side System Tray (Quick Settings + Clock/Notifications)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Surface(
                            onClick = onQuickSettingsClick,
                            shape = RoundedCornerShape(8.dp),
                            color = if (isQuickSettingsOpen) acrylic.subtleHover else Color.Transparent,
                            modifier = Modifier.testTag("taskbar_quick_settings"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (systemStatus.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                                    contentDescription = if (systemStatus.isWifiConnected) "Wi-Fi connected" else "Wi-Fi disconnected",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp),
                                )
                                Icon(
                                    imageVector = if (systemStatus.mediaVolume > 0) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeMute,
                                    contentDescription = "Volume ${systemStatus.mediaVolume}",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp),
                                )
                                Icon(
                                    imageVector = when {
                                        systemStatus.isCharging -> Icons.Rounded.BatteryChargingFull
                                        systemStatus.batteryPercent >= 90 -> Icons.Rounded.BatteryFull
                                        else -> Icons.Rounded.BatteryStd
                                    },
                                    contentDescription = "Battery ${systemStatus.batteryPercent}%",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        Surface(
                            onClick = onClockClick,
                            shape = RoundedCornerShape(8.dp),
                            color = if (isNotificationCenterOpen) acrylic.subtleHover else Color.Transparent,
                            modifier = Modifier.testTag("taskbar_clock"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 8.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.End,
                            ) {
                                Text(
                                    text = timeText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 13.sp,
                                )
                                Text(
                                    text = dateShort,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 12.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskbarIconButton(
    active: Boolean,
    isRunning: Boolean,
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    val acrylic = LocalAcrylicColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (active) acrylic.subtleHover else Color.Transparent,
        modifier = Modifier
            .width(48.dp)
            .height(48.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
            if (isRunning) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp)
                        .width(if (active) 16.dp else 6.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                )
            }
        }
    }
}
