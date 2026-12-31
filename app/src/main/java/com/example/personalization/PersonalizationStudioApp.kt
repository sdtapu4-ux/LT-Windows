package com.example.personalization

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.datastore.IconSizePreset
import com.example.datastore.LauncherSettings
import com.example.datastore.TaskbarAlignment
import com.example.datastore.ThemeMode
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.LocalAcrylicColors
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun PersonalizationStudioApp(
    settings: LauncherSettings,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetIconSize: (IconSizePreset) -> Unit,
    onSetTaskbarAlignment: (TaskbarAlignment) -> Unit,
    onSetTaskbarVisible: (Boolean) -> Unit,
    onSetTaskbarAutoHide: (Boolean) -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onSetWallpaperPreset: (String) -> Unit,
    onPickCustomWallpaper: (android.net.Uri) -> Unit,
    onSaveMetrics: (taskbarHeightDp: Float, taskbarOpacity: Float, iconSpacingDp: Float) -> Unit,
    onImportThemeJson: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val acrylic = LocalAcrylicColors.current
    val scope = rememberCoroutineScope()
    var tbHeight by remember(settings.taskbarHeightDp) { mutableFloatStateOf(settings.taskbarHeightDp) }
    var tbOpacity by remember(settings.taskbarOpacity) { mutableFloatStateOf(settings.taskbarOpacity) }
    var iconSpacing by remember(settings.iconSpacingDp) { mutableFloatStateOf(settings.iconSpacingDp) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCustomWallpaper(uri)
    }
    val exportTheme = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val json = JSONObject().apply {
                put("type", "lt_theme_v3")
                put("themeMode", settings.themeMode.name)
                put("accentPreset", settings.accentPreset.name)
                put("wallpaperPresetId", settings.wallpaperPresetId)
                put("iconSize", settings.iconSize.name)
                put("taskbarAlignment", settings.taskbarAlignment.name)
                put("taskbarHeightDp", tbHeight.toDouble())
                put("taskbarOpacity", tbOpacity.toDouble())
                put("iconSpacingDp", iconSpacing.toDouble())
            }.toString(2)
            context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            onToast("Theme exported as JSON")
        }.onFailure { onToast("Theme export failed") }
    }
    val importTheme = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
                onImportThemeJson(raw)
            }.onFailure { onToast("Invalid theme file") }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = "Theme", tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Theme & Accent", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ThemeMode.entries.forEach { m ->
                            FilterChip(selected = settings.themeMode == m, onClick = { onSetThemeMode(m) }, label = { Text(m.name) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccentPreset.entries.forEach { preset ->
                            FilterChip(selected = settings.accentPreset == preset, onClick = { onSetAccentPreset(preset) }, label = { Text(preset.label) })
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Icon Studio & Wallpaper", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconSizePreset.entries.forEach { s ->
                            FilterChip(selected = settings.iconSize == s, onClick = { onSetIconSize(s) }, label = { Text(s.label) })
                        }
                    }
                    Text("Icon spacing: ${iconSpacing.toInt()} dp", style = MaterialTheme.typography.labelSmall)
                    Slider(value = iconSpacing, onValueChange = { iconSpacing = it }, onValueChangeFinished = { onSaveMetrics(tbHeight, tbOpacity, iconSpacing) }, valueRange = 4f..24f)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("azure", "dawn", "aurora", "sunset").forEach { id ->
                            FilterChip(selected = settings.wallpaperPresetId == id, onClick = { onSetWallpaperPreset(id) }, label = { Text(id.replaceFirstChar(Char::uppercase)) })
                        }
                    }
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = "Pick wallpaper", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choose Custom Wallpaper")
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Taskbar Studio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TaskbarAlignment.entries.forEach { al ->
                            FilterChip(selected = settings.taskbarAlignment == al, onClick = { onSetTaskbarAlignment(al) }, label = { Text(al.name) })
                        }
                    }
                    Text("Taskbar height: ${tbHeight.toInt()} dp", style = MaterialTheme.typography.labelSmall)
                    Slider(value = tbHeight, onValueChange = { tbHeight = it }, onValueChangeFinished = { onSaveMetrics(tbHeight, tbOpacity, iconSpacing) }, valueRange = 48f..76f)
                    Text("Taskbar opacity: ${(tbOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = tbOpacity, onValueChange = { tbOpacity = it }, onValueChangeFinished = { onSaveMetrics(tbHeight, tbOpacity, iconSpacing) }, valueRange = 0.45f..1.0f)
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Taskbar visible", modifier = Modifier.weight(1f)); Switch(checked = settings.taskbarVisible, onCheckedChange = onSetTaskbarVisible) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Auto-hide taskbar", modifier = Modifier.weight(1f)); Switch(checked = settings.taskbarAutoHide, onCheckedChange = onSetTaskbarAutoHide) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("24-hour clock", modifier = Modifier.weight(1f)); Switch(checked = settings.use24HourClock, onCheckedChange = onSetUse24HourClock) }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { exportTheme.launch("LT_Theme.json") }, modifier = Modifier.weight(1f).height(48.dp).testTag("personalization_export_btn"), shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Rounded.Download, contentDescription = "Export theme", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export Theme")
                }
                OutlinedButton(onClick = { importTheme.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Rounded.Upload, contentDescription = "Import theme", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Theme")
                }
            }
        }
    }
}
