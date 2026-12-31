package com.example.photostudio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LtPermissionManager
import com.example.core.MediaUtils
import com.example.database.MediaProjectEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class PhotoEditState(
    val brightness: Float = 0f,     // -100..100
    val contrast: Float = 1f,       // 0.5..2.0
    val saturation: Float = 1f,     // 0..2.0
    val warmth: Float = 0f,         // -40..40
    val rotationDeg: Float = 0f,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val filter: String = "NONE",    // NONE, GRAY, SEPIA, COOL, VINTAGE
    val cropRatio: String = "ORIG", // ORIG, 1:1, 4:3, 16:9
    val watermarkText: String = "",
    val borderWidthPx: Int = 0,
    val exportQuality: Int = 90,
)

@Composable
fun PhotoStudioApp(
    onSaveProject: (MediaProjectEntity) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sourceUri by remember { mutableStateOf<Uri?>(null) }
    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var edit by remember { mutableStateOf(PhotoEditState()) }
    val undoStack = remember { mutableStateListOf<PhotoEditState>() }
    val redoStack = remember { mutableStateListOf<PhotoEditState>() }
    var showOriginal by remember { mutableStateOf(false) }
    var lastExportedFile by remember { mutableStateOf<File?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var activeSection by remember { mutableStateOf("ADJUST") }

    fun pushEdit(next: PhotoEditState) {
        undoStack.add(edit)
        if (undoStack.size > 20) undoStack.removeAt(0)
        redoStack.clear()
        edit = next
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            sourceUri = uri
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { MediaUtils.decodeSampledBitmap(context, uri, 1080) }
                if (bmp != null) {
                    sourceBitmap = bmp
                    edit = PhotoEditState()
                    undoStack.clear()
                    redoStack.clear()
                    onToast("Loaded ${bmp.width}×${bmp.height} (memory-safe)")
                } else onToast("Could not decode selected image")
            }
        }
    }

    val previewBitmap = remember(sourceBitmap, edit, showOriginal) {
        val base = sourceBitmap ?: return@remember null
        if (showOriginal) base else renderEditedBitmap(base, edit, previewOnly = true)
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("LT Photo Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(enabled = undoStack.isNotEmpty(), onClick = {
                redoStack.add(edit)
                edit = undoStack.removeAt(undoStack.lastIndex)
            }) { Icon(Icons.Rounded.Undo, "Undo", modifier = Modifier.size(18.dp)) }
            IconButton(enabled = redoStack.isNotEmpty(), onClick = {
                undoStack.add(edit)
                edit = redoStack.removeAt(redoStack.lastIndex)
            }) { Icon(Icons.Rounded.Redo, "Redo", modifier = Modifier.size(18.dp)) }
            IconButton(enabled = sourceBitmap != null, onClick = { pushEdit(PhotoEditState()) }) {
                Icon(Icons.Rounded.Refresh, "Reset", modifier = Modifier.size(18.dp))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import", style = MaterialTheme.typography.labelSmall)
            }
            if (sourceBitmap != null) {
                OutlinedButton(onClick = { showOriginal = !showOriginal }) {
                    Icon(Icons.Rounded.Compare, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showOriginal) "Original" else "Edited", style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    enabled = !isProcessing,
                    onClick = {
                        val src = sourceBitmap ?: return@Button
                        isProcessing = true
                        scope.launch {
                            val saved = withContext(Dispatchers.IO) {
                                val out = renderEditedBitmap(src, edit, previewOnly = false)
                                val file = MediaUtils.saveBitmapToGalleryOrApp(
                                    context,
                                    out,
                                    "LT_Photo_${System.currentTimeMillis()}.jpg",
                                    "PhotoStudio",
                                    Bitmap.CompressFormat.JPEG,
                                    edit.exportQuality,
                                )
                                if (out !== src) out.recycle()
                                file
                            }
                            isProcessing = false
                            if (saved != null) {
                                lastExportedFile = saved
                                onSaveProject(
                                    MediaProjectEntity(
                                        id = UUID.randomUUID().toString(),
                                        studioType = "PHOTO",
                                        title = saved.name,
                                        sourceUri = sourceUri?.toString().orEmpty(),
                                        outputPath = saved.absolutePath,
                                        metaSummary = "${src.width}×${src.height} • ${edit.filter} • Q${edit.exportQuality}",
                                    )
                                )
                                onToast("Saved ${saved.name}")
                            } else onToast("Export failed (check storage)")
                        }
                    },
                ) {
                    Icon(Icons.Rounded.Save, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isProcessing) "Saving…" else "Save", style = MaterialTheme.typography.labelSmall)
                }
                if (lastExportedFile != null) {
                    IconButton(onClick = { LtPermissionManager.shareFile(context, lastExportedFile!!, "image/jpeg", "Share Edited Photo") }) {
                        Icon(Icons.Rounded.Share, "Share", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).background(Color(0xFF111827), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Photo preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.PhotoLibrary, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Import a photo using the zero-permission Android Photo Picker", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f))
                }
            }
        }

        if (sourceBitmap != null) {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ADJUST", "FILTERS", "TRANSFORM", "FRAME", "INFO").forEach { sec ->
                    FilterChip(selected = activeSection == sec, onClick = { activeSection = sec }, label = { Text(sec, style = MaterialTheme.typography.labelSmall) })
                }
            }
            Column(modifier = Modifier.fillMaxWidth().height(170.dp).verticalScroll(rememberScrollState())) {
                when (activeSection) {
                    "ADJUST" -> {
                        Text("Brightness (${edit.brightness.toInt()})", style = MaterialTheme.typography.labelSmall)
                        Slider(edit.brightness, { edit = edit.copy(brightness = it) }, valueRange = -100f..100f)
                        Text("Contrast (${"%.2f".format(edit.contrast)})", style = MaterialTheme.typography.labelSmall)
                        Slider(edit.contrast, { edit = edit.copy(contrast = it) }, valueRange = 0.5f..2.0f)
                        Text("Saturation (${"%.2f".format(edit.saturation)})", style = MaterialTheme.typography.labelSmall)
                        Slider(edit.saturation, { edit = edit.copy(saturation = it) }, valueRange = 0f..2.0f)
                        Text("Warmth (${edit.warmth.toInt()})", style = MaterialTheme.typography.labelSmall)
                        Slider(edit.warmth, { edit = edit.copy(warmth = it) }, valueRange = -40f..40f)
                    }
                    "FILTERS" -> {
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("NONE", "GRAY", "SEPIA", "COOL", "VINTAGE").forEach { f ->
                                FilterChip(selected = edit.filter == f, onClick = { pushEdit(edit.copy(filter = f)) }, label = { Text(f) })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Export JPEG Quality: ${edit.exportQuality}%", style = MaterialTheme.typography.labelSmall)
                        Slider(edit.exportQuality.toFloat(), { edit = edit.copy(exportQuality = it.toInt()) }, valueRange = 40f..100f)
                    }
                    "TRANSFORM" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { pushEdit(edit.copy(rotationDeg = (edit.rotationDeg + 90f) % 360f)) }) {
                                Icon(Icons.Rounded.RotateRight, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Rotate 90°")
                            }
                            OutlinedButton(onClick = { pushEdit(edit.copy(flipH = !edit.flipH)) }) {
                                Icon(Icons.Rounded.Flip, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Flip H")
                            }
                            OutlinedButton(onClick = { pushEdit(edit.copy(flipV = !edit.flipV)) }) {
                                Text("Flip V")
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("ORIG", "1:1", "4:3", "16:9").forEach { r ->
                                FilterChip(
                                    selected = edit.cropRatio == r,
                                    onClick = { pushEdit(edit.copy(cropRatio = r)) },
                                    leadingIcon = { Icon(Icons.Rounded.Crop, null, Modifier.size(14.dp)) },
                                    label = { Text(r) },
                                )
                            }
                        }
                    }
                    "FRAME" -> {
                        OutlinedTextField(
                            value = edit.watermarkText,
                            onValueChange = { edit = edit.copy(watermarkText = it) },
                            label = { Text("Watermark / Text Overlay") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Border Frame: ${edit.borderWidthPx}px", style = MaterialTheme.typography.labelSmall)
                        Slider(edit.borderWidthPx.toFloat(), { edit = edit.copy(borderWidthPx = it.toInt()) }, valueRange = 0f..48f)
                    }
                    "INFO" -> {
                        val b = sourceBitmap!!
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Text("Original decoded: ${b.width} × ${b.height} px", style = MaterialTheme.typography.bodySmall)
                                Text("Non-destructive: original photo is untouched.", style = MaterialTheme.typography.bodySmall)
                                Text("Last export: ${lastExportedFile?.name ?: "Not saved yet"}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun renderEditedBitmap(src: Bitmap, edit: PhotoEditState, previewOnly: Boolean): Bitmap {
    // Crop
    val targetRatio = when (edit.cropRatio) {
        "1:1" -> 1f
        "4:3" -> 4f / 3f
        "16:9" -> 16f / 9f
        else -> null
    }
    var cw = src.width
    var ch = src.height
    var cx = 0
    var cy = 0
    if (targetRatio != null) {
        val currentRatio = cw.toFloat() / ch.toFloat().coerceAtLeast(1f)
        if (currentRatio > targetRatio) {
            cw = (ch * targetRatio).toInt().coerceAtLeast(1)
            cx = (src.width - cw) / 2
        } else {
            ch = (cw / targetRatio).toInt().coerceAtLeast(1)
            cy = (src.height - ch) / 2
        }
    }
    val cropped = Bitmap.createBitmap(src, cx, cy, cw, ch)
    val matrix = Matrix().apply {
        postScale(if (edit.flipH) -1f else 1f, if (edit.flipV) -1f else 1f)
        postRotate(edit.rotationDeg)
    }
    val transformed = Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, matrix, true)
    if (cropped !== src && cropped !== transformed) cropped.recycle()

    val scaleDown = if (previewOnly && maxOf(transformed.width, transformed.height) > 720) {
        720f / maxOf(transformed.width, transformed.height)
    } else 1f
    val outW = (transformed.width * scaleDown).toInt().coerceAtLeast(1)
    val outH = (transformed.height * scaleDown).toInt().coerceAtLeast(1)
    val border = (edit.borderWidthPx * scaleDown).toInt().coerceAtLeast(0)

    val out = Bitmap.createBitmap(outW + border * 2, outH + border * 2, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    if (border > 0) canvas.drawColor(AColor.WHITE)

    val cm = ColorMatrix().apply { setSaturation(edit.saturation) }
    val c = edit.contrast
    val b = edit.brightness
    val w = edit.warmth
    val adjust = ColorMatrix(
        floatArrayOf(
            c, 0f, 0f, 0f, b + w,
            0f, c, 0f, 0f, b,
            0f, 0f, c, 0f, b - w,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    cm.postConcat(adjust)
    when (edit.filter) {
        "GRAY" -> cm.postConcat(ColorMatrix().apply { setSaturation(0f) })
        "SEPIA" -> cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    0.393f, 0.769f, 0.189f, 0f, 0f,
                    0.349f, 0.686f, 0.168f, 0f, 0f,
                    0.272f, 0.534f, 0.131f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
        "COOL" -> cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    0.90f, 0f, 0f, 0f, -10f,
                    0f, 1.0f, 0f, 0f, 0f,
                    0f, 0f, 1.15f, 0f, 16f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
        "VINTAGE" -> cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    0.95f, 0.1f, 0f, 0f, 12f,
                    0.05f, 0.9f, 0.05f, 0f, 4f,
                    0f, 0.05f, 0.8f, 0f, -10f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) }
    canvas.drawBitmap(
        transformed,
        android.graphics.Rect(0, 0, transformed.width, transformed.height),
        android.graphics.Rect(border, border, border + outW, border + outH),
        paint,
    )
    if (edit.watermarkText.isNotBlank()) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AColor.argb(215, 255, 255, 255)
            textSize = (outW * 0.055f).coerceIn(18f, 64f)
            setShadowLayer(4f, 1f, 1f, AColor.BLACK)
        }
        canvas.drawText(edit.watermarkText, border + 20f, border + outH - 24f, textPaint)
    }
    if (transformed !== src) transformed.recycle()
    return out
}
