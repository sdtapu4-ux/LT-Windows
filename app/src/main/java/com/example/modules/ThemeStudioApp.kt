package com.example.modules

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.commonui.SettingsSectionCard
import com.example.datastore.IconSizePreset
import com.example.datastore.LauncherSettings
import com.example.datastore.StartMenuLayout
import com.example.datastore.TaskbarAlignment
import com.example.datastore.ThemeMode
import com.example.datastore.WallpaperScaleMode
import com.example.ui.theme.AccentPreset
import com.example.wallpaper.BuiltInWallpapers

@Composable
fun ThemeStudioApp(
    settings: LauncherSettings,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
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
) {
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCustomWallpaperUri(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("theme_studio_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionCard(title = "Live Theme Preview") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("LT Windows 11 Studio", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Theme: ${settings.themeMode.name} • Accent: ${settings.accentPreset.label} • Icons: ${settings.iconSize.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = {}) { Text("Primary Fluent Button") }
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Appearance & Accent Color") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val selected = settings.accentPreset == preset
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(preset.darkPrimary)
                                    .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline, CircleShape)
                                    .clickable { onSetAccentPreset(preset) },
                            )
                            Text(preset.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Wallpapers") {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BuiltInWallpapers.forEach { wp ->
                        val selected = settings.wallpaperPresetId == wp.id && settings.customWallpaperPath == null
                        Surface(
                            onClick = { onSelectWallpaperPreset(wp.id) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        ) {
                            Column(modifier = Modifier.width(104.dp)) {
                                AsyncImage(
                                    model = wp.resId,
                                    contentDescription = wp.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(64.dp),
                                )
                                Text(wp.title, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(6.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Choose Custom Wallpaper Photo")
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WallpaperScaleMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.wallpaperScaleMode == mode,
                            onClick = { onSetWallpaperScaleMode(mode) },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Wallpaper Dimming: ${(settings.wallpaperDimAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = settings.wallpaperDimAlpha, onValueChange = onSetWallpaperDim, valueRange = 0f..0.45f)
            }
        }

        item {
            SettingsSectionCard(title = "Desktop Icons & Taskbar") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconSizePreset.entries.forEach { size ->
                        FilterChip(
                            selected = settings.iconSize == size,
                            onClick = { onSetIconSize(size) },
                            label = { Text(size.label) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskbarAlignment.entries.forEach { align ->
                        FilterChip(
                            selected = settings.taskbarAlignment == align,
                            onClick = { onSetTaskbarAlignment(align) },
                            label = { Text(align.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                StudioSwitchRow("Show Taskbar", settings.taskbarVisible, onSetTaskbarVisible)
                StudioSwitchRow("Auto-Hide Taskbar", settings.taskbarAutoHide, onSetTaskbarAutoHide)
                StudioSwitchRow("Fluent Animations", settings.animationsEnabled, onSetAnimationsEnabled)
            }
        }

        item {
            SettingsSectionCard(title = "Start Menu Layout") {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StartMenuLayout.entries.forEach { layout ->
                        FilterChip(
                            selected = settings.startMenuLayout == layout,
                            onClick = { onSetStartMenuLayout(layout) },
                            label = { Text(layout.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
