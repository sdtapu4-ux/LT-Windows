package com.example.builtinapps

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.commonui.SettingsSectionCard
import com.example.launcher.DeviceHardwareSummary
import com.example.launcher.LiveSystemStatus
import com.example.modules.LtWorkspaceFiles
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.wallpaper.BuiltInWallpapers
import java.io.File

@Composable
fun ImageViewerApp(
    initialImagePath: String?,
    onSetWallpaperUri: (Uri) -> Unit,
    onSetWallpaperFile: (String) -> Unit,
    onSetWallpaperPreset: (String) -> Unit,
    onToast: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFilePath by remember(initialImagePath) { mutableStateOf(initialImagePath) }
    var selectedPresetIndex by remember { mutableStateOf(0) }
    var scale by remember { mutableFloatStateOf(1f) }
    var rotation by remember { mutableFloatStateOf(0f) }
    var flipHorizontal by remember { mutableStateOf(false) }
    var showEditControls by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(0f) } // -100..100
    var contrast by remember { mutableFloatStateOf(1f) } // 0.5..1.8
    var saturation by remember { mutableFloatStateOf(1f) } // 0..2
    var grayscale by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedFilePath = null
            scale = 1f
            rotation = 0f
            flipHorizontal = false
            brightness = 0f
            contrast = 1f
            saturation = 1f
            grayscale = false
        }
    }

    val transformState = rememberTransformableState { zoomChange, _, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 4f)
    }

    val activePreset = BuiltInWallpapers[selectedPresetIndex % BuiltInWallpapers.size]
    val imageModel: Any = when {
        selectedUri != null -> selectedUri!!
        selectedFilePath != null && File(selectedFilePath!!).exists() -> File(selectedFilePath!!)
        else -> activePreset.resId
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(activePreset.resId) else null

    val effectiveSaturation = if (grayscale) 0f else saturation
    val editColorMatrix = remember(brightness, contrast, effectiveSaturation) {
        val sat = ColorMatrix().apply { setSaturation(effectiveSaturation) }
        val t = (1f - contrast) * 128f + brightness
        val bc = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, t,
                0f, contrast, 0f, 0f, t,
                0f, 0f, contrast, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        sat.postConcat(bc)
        sat
    }

    fun saveEditedCopy(shareAfter: Boolean) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 1 }
            val src = when {
                selectedUri != null -> context.contentResolver.openInputStream(selectedUri!!)?.use { BitmapFactory.decodeStream(it, null, opts) }
                selectedFilePath != null && File(selectedFilePath!!).exists() -> BitmapFactory.decodeFile(selectedFilePath, opts)
                else -> BitmapFactory.decodeResource(context.resources, activePreset.resId, opts)
            } ?: error("Could not decode image")

            val mat = Matrix().apply {
                if (flipHorizontal) postScale(-1f, 1f)
                if (rotation != 0f) postRotate(rotation)
            }
            val transformed = Bitmap.createBitmap(src, 0, 0, src.width, src.height, mat, true)
            val out = Bitmap.createBitmap(transformed.width, transformed.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(editColorMatrix) }
            canvas.drawBitmap(transformed, 0f, 0f, paint)
            val outFile = File(LtWorkspaceFiles.picturesDir(context), "lt_photo_${System.currentTimeMillis()}.png")
            outFile.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (transformed != src) transformed.recycle()
            src.recycle()
            out.recycle()
            selectedFilePath = outFile.absolutePath
            selectedUri = null
            onToast("Saved ${outFile.name}")
            if (shareAfter) LtWorkspaceFiles.shareFile(context, outFile, onToast)
        }.onFailure {
            onToast("Save failed: ${it.localizedMessage ?: "error"}")
        }
    }

    Column(modifier = Modifier.fillMaxSize().testTag("image_viewer_app")) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            ) {
                Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open")
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { showEditControls = !showEditControls }) {
                Icon(Icons.Rounded.Tune, "Edit image", tint = if (showEditControls) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = { flipHorizontal = !flipHorizontal }) {
                Icon(Icons.Rounded.Flip, "Flip horizontal")
            }
            IconButton(onClick = { rotation = (rotation + 90f) % 360f }) {
                Icon(Icons.AutoMirrored.Rounded.RotateRight, "Rotate 90 degrees")
            }
            IconButton(onClick = {
                scale = 1f; rotation = 0f; flipHorizontal = false
                brightness = 0f; contrast = 1f; saturation = 1f; grayscale = false
            }) {
                Icon(Icons.Rounded.Refresh, "Reset edits")
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .transformable(state = transformState),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = imageModel,
                contentDescription = "Viewed photo",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(editColorMatrix.array)),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = if (flipHorizontal) -scale else scale,
                        scaleY = scale,
                        rotationZ = rotation,
                    ),
            )
        }

        if (showEditControls) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Brightness", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(74.dp))
                    Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -80f..80f, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Contrast", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(74.dp))
                    Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.5f..1.8f, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Saturation", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(74.dp))
                    Slider(value = saturation, onValueChange = { saturation = it; grayscale = false }, valueRange = 0f..2f, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(6.dp))
                    FilterChip(selected = grayscale, onClick = { grayscale = !grayscale }, label = { Text("B&W") })
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = { saveEditedCopy(shareAfter = false) }) {
                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save")
            }
            IconButton(onClick = { saveEditedCopy(shareAfter = true) }) {
                Icon(Icons.Rounded.Share, "Share photo")
            }
            OutlinedButton(
                onClick = {
                    selectedUri = null
                    selectedFilePath = null
                    selectedPresetIndex = (selectedPresetIndex + 1) % BuiltInWallpapers.size
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Next")
            }
            Button(
                onClick = {
                    when {
                        selectedUri != null -> onSetWallpaperUri(selectedUri!!)
                        selectedFilePath != null -> onSetWallpaperFile(selectedFilePath!!)
                        else -> onSetWallpaperPreset(activePreset.id)
                    }
                },
                modifier = Modifier.weight(1.2f),
            ) {
                Icon(Icons.Rounded.Wallpaper, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Wallpaper")
            }
        }
    }
}

@Composable
fun SystemInfoApp(
    hardware: DeviceHardwareSummary,
    systemStatus: LiveSystemStatus,
    isDefaultHome: Boolean,
    onRefresh: () -> Unit,
) {
    val usedRamMb = (hardware.totalRamMb - hardware.availableRamMb).coerceAtLeast(0L)
    val ramProgress = if (hardware.totalRamMb > 0L) usedRamMb.toFloat() / hardware.totalRamMb.toFloat() else 0f
    val usedStorageGb = (hardware.totalStorageGb - hardware.freeStorageGb).coerceAtLeast(0f)
    val storageProgress = if (hardware.totalStorageGb > 0f) usedStorageGb / hardware.totalStorageGb else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("system_info_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionCard(title = "Device Specifications") {
                InfoRow("Manufacturer", hardware.manufacturer)
                InfoRow("Model", hardware.model)
                InfoRow("Android Version", "Android ${hardware.androidVersion} (API ${hardware.apiLevel})")
                InfoRow("CPU Architecture", hardware.cpuAbi)
                InfoRow("Screen", "${hardware.screenResolution} @ ${hardware.screenDensityDpi} dpi")
                InfoRow("Default Home Active", if (isDefaultHome) "Yes" else "No")
            }
        }

        item {
            SettingsSectionCard(title = "Memory (RAM)") {
                Text(
                    text = "$usedRamMb MB used of ${hardware.totalRamMb} MB (${hardware.availableRamMb} MB free)",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(progress = { ramProgress }, modifier = Modifier.fillMaxWidth())
            }
        }

        item {
            SettingsSectionCard(title = "Internal Storage") {
                Text(
                    text = "%.1f GB used of %.1f GB (%.1f GB free)".format(usedStorageGb, hardware.totalStorageGb, hardware.freeStorageGb),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(progress = { storageProgress }, modifier = Modifier.fillMaxWidth())
            }
        }

        item {
            SettingsSectionCard(title = "Battery & Power") {
                InfoRow("Level", "${systemStatus.batteryPercent}%${if (systemStatus.isCharging) " (Charging)" else ""}")
                InfoRow("Health", systemStatus.batteryHealth)
                InfoRow("Temperature", "%.1f °C".format(systemStatus.batteryTempCelsius))
            }
        }

        item {
            OutlinedButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text("Refresh System Readings")
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), fontWeight = FontWeight.Medium)
    }
}
