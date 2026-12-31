package com.example.settings

import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Start
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.commonui.SettingsSectionCard
import com.example.datastore.IconSizePreset
import com.example.datastore.LauncherSettings
import com.example.datastore.StartMenuLayout
import com.example.datastore.TaskbarAlignment
import com.example.datastore.ThemeMode
import com.example.datastore.WallpaperScaleMode
import com.example.launcher.AppRepository
import com.example.launcher.LiveSystemStatus
import com.example.wallpaper.BuiltInWallpapers

private enum class SettingsCategory(val title: String, val icon: ImageVector) {
    SYSTEM("System", Icons.Rounded.Computer),
    PERSONALIZATION("Personalization", Icons.Rounded.Palette),
    APPS("Apps", Icons.Rounded.Apps),
    DESKTOP("Desktop", Icons.Rounded.DesktopWindows),
    TASKBAR("Taskbar", Icons.Rounded.Dock),
    START_MENU("Start Menu", Icons.Rounded.Start),
    DISPLAY("Display", Icons.Rounded.Monitor),
    SOUND("Sound", Icons.AutoMirrored.Rounded.VolumeUp),
    LANGUAGE("Language", Icons.Rounded.Language),
    ABOUT("About", Icons.Rounded.Info),
}

@Composable
fun SettingsApp(
    initialCategoryName: String?,
    settings: LauncherSettings,
    systemStatus: LiveSystemStatus,
    isDefaultHome: Boolean,
    currentDefaultLauncher: String,
    installedAppsCount: Int,
    appRepository: AppRepository,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSelectWallpaperPreset: (String) -> Unit,
    onPickCustomWallpaperUri: (Uri) -> Unit,
    onSetWallpaperScaleMode: (WallpaperScaleMode) -> Unit,
    onSetWallpaperDim: (Float) -> Unit,
    onSetIconSize: (IconSizePreset) -> Unit,
    onSetTaskbarAlignment: (TaskbarAlignment) -> Unit,
    onSetTaskbarVisible: (Boolean) -> Unit,
    onSetTaskbarAutoHide: (Boolean) -> Unit,
    onSetStartMenuLayout: (StartMenuLayout) -> Unit,
    onSetAnimationsEnabled: (Boolean) -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onSetShowDesktopClock: (Boolean) -> Unit,
    onSetLanguageLabel: (String) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onResetDesktopGrid: () -> Unit,
    onResetAllSettings: () -> Unit,
    onOpenAppDrawer: () -> Unit,
    onOpenSystemInfo: () -> Unit,
) {
    var selectedCategory by remember(initialCategoryName) {
        mutableStateOf(
            SettingsCategory.entries.firstOrNull {
                it.title.equals(initialCategoryName, ignoreCase = true)
            } ?: SettingsCategory.SYSTEM
        )
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickCustomWallpaperUri(uri)
    }

    Column(modifier = Modifier.fillMaxSize().testTag("settings_app")) {
        // Horizontal category chip bar for compact and expanded screens
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.title) },
                    leadingIcon = {
                        Icon(cat.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (selectedCategory) {
                SettingsCategory.SYSTEM -> {
                    item {
                        SettingsSectionCard(title = "Default Home Launcher") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isDefaultHome) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isDefaultHome) "Active Default Home Launcher" else "Current default: $currentDefaultLauncher",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "Switch between LT Windows 11 Launcher and your previous launcher anytime.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { appRepository.openDefaultHomeSettings() },
                                    modifier = Modifier.testTag("settings_default_home_button"),
                                ) {
                                    Text(if (isDefaultHome) "Switch Home App" else "Set as Default")
                                }
                                OutlinedButton(onClick = onOpenSystemInfo) {
                                    Text("System Info")
                                }
                            }
                        }
                    }
                    item {
                        SettingsSectionCard(title = "Performance & Android System") {
                            ToggleRow(
                                title = "Fluent animations",
                                subtitle = "Turn off for extra speed on 3 GB RAM devices",
                                checked = settings.animationsEnabled,
                                onCheckedChange = onSetAnimationsEnabled,
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { appRepository.openAndroidSettings(Settings.ACTION_SETTINGS) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Open Android System Settings")
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onResetAllSettings,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Reset Launcher Preferences")
                            }
                        }
                    }
                }

                SettingsCategory.PERSONALIZATION -> {
                    item {
                        SettingsSectionCard(title = "Appearance Theme") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = settings.themeMode == mode,
                                        onClick = { onSetThemeMode(mode) },
                                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                    )
                                }
                            }
                        }
                    }
                    item {
                        SettingsSectionCard(title = "Wallpapers") {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.height(290.dp),
                            ) {
                                items(BuiltInWallpapers, key = { it.id }) { wp ->
                                    val isSelected = settings.wallpaperPresetId == wp.id && settings.customWallpaperPath == null
                                    val previewPainter = if (LocalInspectionMode.current) painterResource(wp.resId) else null
                                    Surface(
                                        onClick = { onSelectWallpaperPreset(wp.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            if (isSelected) 2.5.dp else 1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        ),
                                    ) {
                                        Box(modifier = Modifier.aspectRatio(1.1f)) {
                                            AsyncImage(
                                                model = wp.resId,
                                                contentDescription = wp.title,
                                                placeholder = previewPainter,
                                                error = previewPainter,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .fillMaxWidth(),
                                            ) {
                                                Text(
                                                    text = wp.title,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Choose Custom Wallpaper")
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WallpaperScaleMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = settings.wallpaperScaleMode == mode,
                                        onClick = { onSetWallpaperScaleMode(mode) },
                                        label = { Text(mode.label) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("Wallpaper Dimming: ${(settings.wallpaperDimAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = settings.wallpaperDimAlpha,
                                onValueChange = onSetWallpaperDim,
                                valueRange = 0f..0.45f,
                            )
                        }
                    }
                }

                SettingsCategory.APPS -> {
                    item {
                        SettingsSectionCard(title = "Installed Applications") {
                            Text("Detected $installedAppsCount launchable Android apps via PackageManager.", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(6.dp))
                            Text("Hidden shortcuts: ${settings.hiddenApps.size} (hiding never uninstalls an app).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onOpenAppDrawer) { Text("Open App Drawer") }
                                OutlinedButton(onClick = { appRepository.openAndroidSettings(Settings.ACTION_APPLICATION_SETTINGS) }) {
                                    Text("Android Apps")
                                }
                            }
                        }
                    }
                }

                SettingsCategory.DESKTOP -> {
                    item {
                        SettingsSectionCard(title = "Desktop Icons & Clock") {
                            Text("Icon size", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconSizePreset.entries.forEach { size ->
                                    FilterChip(
                                        selected = settings.iconSize == size,
                                        onClick = { onSetIconSize(size) },
                                        label = { Text(size.label) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            ToggleRow(
                                title = "Show desktop date & clock widget",
                                subtitle = "Displays large Fluent clock centered at top",
                                checked = settings.showDesktopClockWidget,
                                onCheckedChange = onSetShowDesktopClock,
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(onClick = onResetDesktopGrid, modifier = Modifier.fillMaxWidth()) {
                                Text("Reset Desktop Shortcut Positions")
                            }
                        }
                    }
                }

                SettingsCategory.TASKBAR -> {
                    item {
                        SettingsSectionCard(title = "Taskbar Behavior") {
                            Text("Alignment", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = settings.taskbarAlignment == TaskbarAlignment.CENTER,
                                    onClick = { onSetTaskbarAlignment(TaskbarAlignment.CENTER) },
                                    label = { Text("Centered") },
                                )
                                FilterChip(
                                    selected = settings.taskbarAlignment == TaskbarAlignment.LEFT,
                                    onClick = { onSetTaskbarAlignment(TaskbarAlignment.LEFT) },
                                    label = { Text("Left-aligned") },
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            ToggleRow(
                                title = "Show taskbar",
                                subtitle = "Keep bottom Windows taskbar visible",
                                checked = settings.taskbarVisible,
                                onCheckedChange = onSetTaskbarVisible,
                            )
                            Spacer(Modifier.height(8.dp))
                            ToggleRow(
                                title = "Auto-hide taskbar",
                                subtitle = "Collapse to slim handle until tapped",
                                checked = settings.taskbarAutoHide,
                                onCheckedChange = onSetTaskbarAutoHide,
                            )
                            Spacer(Modifier.height(8.dp))
                            ToggleRow(
                                title = "24-hour clock format",
                                subtitle = "Applies to desktop widget and taskbar tray",
                                checked = settings.use24HourClock,
                                onCheckedChange = onSetUse24HourClock,
                            )
                        }
                    }
                }

                SettingsCategory.START_MENU -> {
                    item {
                        SettingsSectionCard(title = "Start Menu Layout") {
                            StartMenuLayout.entries.forEach { layout ->
                                val label = when (layout) {
                                    StartMenuLayout.DEFAULT -> "Balanced (Default)"
                                    StartMenuLayout.MORE_PINS -> "More pins"
                                    StartMenuLayout.MORE_RECOMMENDATIONS -> "More recommendations"
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSetStartMenuLayout(layout) }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (settings.startMenuLayout == layout) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                SettingsCategory.DISPLAY -> {
                    item {
                        SettingsSectionCard(title = "Display & Brightness") {
                            Text("System brightness is controlled safely via Android settings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = { appRepository.openAndroidSettings(Settings.ACTION_DISPLAY_SETTINGS) }) {
                                Text("Open Display Settings")
                            }
                            Spacer(Modifier.height(12.dp))
                            ToggleRow(
                                title = "Smooth window transitions",
                                subtitle = "Enable spring motion across launcher overlays",
                                checked = settings.animationsEnabled,
                                onCheckedChange = onSetAnimationsEnabled,
                            )
                        }
                    }
                }

                SettingsCategory.SOUND -> {
                    item {
                        SettingsSectionCard(title = "Media Volume") {
                            Text("Volume: ${(systemStatus.mediaVolume * 100 / systemStatus.maxMediaVolume)}%", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = systemStatus.mediaVolume.toFloat(),
                                onValueChange = { onVolumeChange(it.toInt()) },
                                valueRange = 0f..systemStatus.maxMediaVolume.toFloat(),
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { appRepository.openAndroidSettings(Settings.ACTION_SOUND_SETTINGS) }) {
                                Text("Android Sound Settings")
                            }
                        }
                    }
                }

                SettingsCategory.LANGUAGE -> {
                    item {
                        SettingsSectionCard(title = "Launcher Language Preference") {
                            Text("Select display preference or change device locale in Android settings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("English", "বাংলা (Bangla)", "हिन्दी").forEach { lang ->
                                    FilterChip(
                                        selected = settings.languageLabel == lang,
                                        onClick = { onSetLanguageLabel(lang) },
                                        label = { Text(lang) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(onClick = { appRepository.openAndroidSettings(Settings.ACTION_LOCALE_SETTINGS) }) {
                                Text("Open Android Language Settings")
                            }
                        }
                    }
                }

                SettingsCategory.ABOUT -> {
                    item {
                        SettingsSectionCard(title = "About LT Windows 11 Launcher") {
                            Text("LT Windows 11 Launcher", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Version 1.0 • Build 1", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(10.dp))
                            Text("Developer: LT Tapu Sutradhar", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "An original Windows 11-inspired Android Home Launcher built with Kotlin, Jetpack Compose, Material 3, and DataStore. No accounts, no tracking, and zero proprietary copyrighted assets.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
